package com.islamencyclopedia.app.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.islamencyclopedia.app.MainActivity
import com.islamencyclopedia.app.R
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.domain.AsrJuristic
import com.islamencyclopedia.app.domain.CalculationMethod
import com.islamencyclopedia.app.domain.PrayerTimeCalculator
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object NotificationChannels {
    const val ADHAN_CHANNEL = "adhan_channel"
    const val REMINDERS_CHANNEL = "reminders_channel"

    fun ensureCreated(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val adhan = NotificationChannel(
            ADHAN_CHANNEL,
            context.getString(R.string.notification_channel_adhan),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات دخول أوقات الصلوات الخمس"
        }
        val rem = NotificationChannel(
            REMINDERS_CHANNEL,
            context.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تذكير بأذكار الصباح والمساء وآية اليوم"
        }
        nm.createNotificationChannel(adhan)
        nm.createNotificationChannel(rem)
    }

    fun showNotification(context: Context, channelId: String, notificationId: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureCreated(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, notificationId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notif)
    }
}

class AdhanNotificationWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {
    override fun doWork(): Result {
        val prayerName = inputData.getString("prayer_name") ?: return Result.success()
        val city = inputData.getString("city") ?: ""
        val timeText = inputData.getString("time_text") ?: ""
        NotificationChannels.showNotification(
            applicationContext,
            NotificationChannels.ADHAN_CHANNEL,
            prayerName.hashCode(),
            "حان الآن وقت صلاة $prayerName",
            "$timeText — $city • حيّ على الصلاة، حيّ على الفلاح"
        )
        return Result.success()
    }
}

class DailyReminderWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {
    override fun doWork(): Result {
        val messages = listOf(
            "أذكار الصباح والمساء" to "لا تنسَ وردك اليومي من الأذكار والقرآن الكريم، فإن بذكر الله تطمئن القلوب.",
            "آية وتدبر" to "خصّص 5 دقائق اليوم لقراءة تفسير آية من كتاب الله في موسوعة الإسلام الشاملة.",
            "تعلم الإسلام" to "خطوة صغيرة كل يوم تصنع علماً نافعاً؛ أكمل درساً جديداً في مسار التعلم."
        )
        val idx = (LocalDate.now().dayOfYear) % messages.size
        NotificationChannels.showNotification(
            applicationContext,
            NotificationChannels.REMINDERS_CHANNEL,
            9001,
            messages[idx].first,
            messages[idx].second
        )
        return Result.success()
    }
}

object ReminderScheduler {
    fun scheduleFromPrefs(context: Context, prefs: UserPrefs) {
        val wm = WorkManager.getInstance(context)
        val zone = runCatching { ZoneId.of(prefs.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val now = ZonedDateTime.now(zone)
        val today = now.toLocalDate()
        val method = CalculationMethod.fromId(prefs.calculationMethod)
        val asr = AsrJuristic.fromId(prefs.asrJuristic)
        val times = PrayerTimeCalculator.calculate(today, prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr)

        val prayers = listOf(
            Triple("fajr", "الفجر", times.fajr to prefs.notifyFajr),
            Triple("dhuhr", "الظهر", times.dhuhr to prefs.notifyDhuhr),
            Triple("asr", "العصر", times.asr to prefs.notifyAsr),
            Triple("maghrib", "المغرب", times.maghrib to prefs.notifyMaghrib),
            Triple("isha", "العشاء", times.isha to prefs.notifyIsha)
        )

        prayers.forEach { (key, nameAr, pair) ->
            val unique = "adhan_$key"
            if (!pair.second) {
                wm.cancelUniqueWork(unique)
                return@forEach
            }
            val parsed = runCatching { LocalTime.parse(pair.first) }.getOrNull() ?: return@forEach
            var target = ZonedDateTime.of(today, parsed, zone)
            if (target.isBefore(now)) target = target.plusDays(1)
            val delayMin = java.time.Duration.between(now, target).toMinutes().coerceAtLeast(1)
            val req = OneTimeWorkRequestBuilder<AdhanNotificationWorker>()
                .setInitialDelay(delayMin, TimeUnit.MINUTES)
                .setInputData(
                    workDataOf(
                        "prayer_name" to nameAr,
                        "city" to prefs.cityName,
                        "time_text" to pair.first
                    )
                )
                .build()
            wm.enqueueUniqueWork(unique, ExistingWorkPolicy.REPLACE, req)
        }

        if (prefs.dailyRemindersEnabled) {
            val dailyReq = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork("daily_reminder", ExistingPeriodicWorkPolicy.UPDATE, dailyReq)
        } else {
            wm.cancelUniqueWork("daily_reminder")
        }
    }
}
