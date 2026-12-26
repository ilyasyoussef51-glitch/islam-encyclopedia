package com.islamencyclopedia.app.domain

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.*

enum class CalculationMethod(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val labelFr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaIntervalMinutes: Int? = null
) {
    MOROCCO_HABOUS("MOROCCO_HABOUS", "وزارة الأوقاف المغربية", "Morocco (Habous)", "Maroc (Habous)", 19.0, 17.0),
    UMM_AL_QURA("UMM_AL_QURA", "أم القرى (مكة المكرمة)", "Umm Al-Qura (Makkah)", "Oumm Al-Qoura (La Mecque)", 18.5, 0.0, 90),
    MWL("MWL", "رابطة العالم الإسلامي", "Muslim World League", "Ligue Islamique Mondiale", 18.0, 17.0),
    EGYPT("EGYPT", "الهيئة المصرية العامة", "Egyptian Survey", "Autorité Égyptienne", 19.5, 17.5),
    ISNA("ISNA", "أمريكا الشمالية (ISNA)", "ISNA (North America)", "ISNA (Amérique du Nord)", 15.0, 15.0),
    KARACHI("KARACHI", "جامعة كراتشي", "Karachi (Islamic Sciences)", "Karachi", 18.0, 18.0);

    companion object {
        fun fromId(id: String): CalculationMethod =
            entries.firstOrNull { it.id == id } ?: MOROCCO_HABOUS
    }
}

enum class AsrJuristic(val id: String, val labelAr: String, val factor: Int) {
    STANDARD("STANDARD", "الجمهور (الشافعي، المالكي، الحنبلي)", 1),
    HANAFI("HANAFI", "الحنفي", 2);

    companion object {
        fun fromId(id: String): AsrJuristic =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class CityLocation(
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

data class DailyPrayerTimes(
    val date: LocalDate,
    val imsak: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val lastThird: String,
    val fajrMinutes: Int,
    val sunriseMinutes: Int,
    val dhuhrMinutes: Int,
    val asrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
)

data class NextPrayerInfo(
    val key: String,
    val nameAr: String,
    val timeFormatted: String,
    val remainingHours: Int,
    val remainingMinutes: Int,
    val remainingSeconds: Int
)

data class RamadanDaySchedule(
    val day: Int,
    val gregorianDate: LocalDate,
    val imsak: String,
    val fajr: String,
    val maghrib: String
)

object PrayerTimeCalculator {

    val CITIES: List<CityLocation> = listOf(
        // Morocco
        CityLocation("الرباط", "Rabat", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        CityLocation("الدار البيضاء", "Casablanca", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        CityLocation("مراكش", "Marrakech", "المغرب", 31.6295, -7.9811, "Africa/Casablanca"),
        CityLocation("فاس", "Fes", "المغرب", 34.0331, -5.0003, "Africa/Casablanca"),
        CityLocation("طنجة", "Tangier", "المغرب", 35.7595, -5.8340, "Africa/Casablanca"),
        CityLocation("أكادير", "Agadir", "المغرب", 30.4278, -9.5981, "Africa/Casablanca"),
        CityLocation("مكناس", "Meknes", "المغرب", 33.8935, -5.5473, "Africa/Casablanca"),
        CityLocation("وجدة", "Oujda", "المغرب", 34.6814, -1.9086, "Africa/Casablanca"),
        CityLocation("تطوان", "Tetouan", "المغرب", 35.5889, -5.3626, "Africa/Casablanca"),
        CityLocation("العيون", "Laayoune", "المغرب", 27.1536, -13.2033, "Africa/El_Aaiun"),
        // Saudi & Gulf
        CityLocation("مكة المكرمة", "Makkah", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        CityLocation("المدينة المنورة", "Madinah", "السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
        CityLocation("الرياض", "Riyadh", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        CityLocation("جدة", "Jeddah", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        CityLocation("الدمام", "Dammam", "السعودية", 26.4207, 50.0888, "Asia/Riyadh"),
        CityLocation("دبي", "Dubai", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        CityLocation("أبوظبي", "Abu Dhabi", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        CityLocation("الدوحة", "Doha", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        CityLocation("الكويت", "Kuwait City", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        CityLocation("مسقط", "Muscat", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        CityLocation("المنامة", "Manama", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        // North Africa
        CityLocation("الجزائر", "Algiers", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        CityLocation("وهران", "Oran", "الجزائر", 35.6971, -0.6308, "Africa/Algiers"),
        CityLocation("قسنطينة", "Constantine", "الجزائر", 36.3650, 6.6147, "Africa/Algiers"),
        CityLocation("تونس", "Tunis", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        CityLocation("صفاقس", "Sfax", "تونس", 34.7406, 10.7603, "Africa/Tunis"),
        CityLocation("طرابلس", "Tripoli", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        CityLocation("القاهرة", "Cairo", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        CityLocation("الإسكندرية", "Alexandria", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        CityLocation("الخرطوم", "Khartoum", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        CityLocation("نواكشوط", "Nouakchott", "موريتانيا", 18.0735, -15.9582, "Africa/Nouakchott"),
        // Levant & Iraq & Yemen
        CityLocation("القدس", "Jerusalem", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityLocation("عمّان", "Amman", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        CityLocation("دمشق", "Damascus", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        CityLocation("بيروت", "Beirut", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        CityLocation("بغداد", "Baghdad", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        CityLocation("صنعاء", "Sana'a", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        // Europe
        CityLocation("باريس", "Paris", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        CityLocation("مرسيليا", "Marseille", "فرنسا", 43.2965, 5.3698, "Europe/Paris"),
        CityLocation("ليون", "Lyon", "فرنسا", 45.7640, 4.8357, "Europe/Paris"),
        CityLocation("بروكسل", "Brussels", "بلجيكا", 50.8503, 4.3517, "Europe/Brussels"),
        CityLocation("لندن", "London", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London"),
        CityLocation("مدريد", "Madrid", "إسبانيا", 40.4168, -3.7038, "Europe/Madrid"),
        CityLocation("برشلونة", "Barcelona", "إسبانيا", 41.3851, 2.1734, "Europe/Madrid"),
        CityLocation("إسطنبول", "Istanbul", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        CityLocation("أنقرة", "Ankara", "تركيا", 39.9334, 32.8597, "Europe/Istanbul"),
        CityLocation("برلين", "Berlin", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        CityLocation("أمستردام", "Amsterdam", "هولندا", 52.3676, 4.9041, "Europe/Amsterdam"),
        CityLocation("روما", "Rome", "إيطاليا", 41.9028, 12.4964, "Europe/Rome"),
        // Asia, Africa & Americas
        CityLocation("كوالالمبور", "Kuala Lumpur", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        CityLocation("جاكرتا", "Jakarta", "إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta"),
        CityLocation("كراتشي", "Karachi", "باكستان", 24.8607, 67.0011, "Asia/Karachi"),
        CityLocation("إسلام آباد", "Islamabad", "باكستان", 33.6844, 73.0479, "Asia/Karachi"),
        CityLocation("دكا", "Dhaka", "بنغلاديش", 23.8103, 90.4125, "Asia/Dhaka"),
        CityLocation("داكار", "Dakar", "السنغال", 14.7167, -17.4677, "Africa/Dakar"),
        CityLocation("نيويورك", "New York", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York"),
        CityLocation("تورونتو", "Toronto", "كندا", 43.6532, -79.3832, "America/Toronto"),
        CityLocation("مونتريال", "Montreal", "كندا", 45.5017, -73.5673, "America/Toronto"),
        CityLocation("لوس أنجلوس", "Los Angeles", "الولايات المتحدة", 34.0522, -118.2437, "America/Los_Angeles"),
        CityLocation("لندن (أونتاريو)", "London ON", "كندا", 42.9849, -81.2453, "America/Toronto"),
        CityLocation("سيدني", "Sydney", "أستراليا", -33.8688, 151.2093, "Australia/Sydney")
    )

    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        method: CalculationMethod = CalculationMethod.MOROCCO_HABOUS,
        asrJuristic: AsrJuristic = AsrJuristic.STANDARD
    ): DailyPrayerTimes {
        val zone = runCatching { ZoneId.of(timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        val offsetHours = date.atTime(12, 0).atZone(zone).offset.totalSeconds / 3600.0

        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)
        val (decl, eqt) = sunPosition(jd)

        val dhuhrUtc = 12.0 + offsetHours - longitude / 15.0 - eqt
        val sunriseOffset = hourAngle(latitude, decl, 0.833) / 15.0
        val fajrOffset = hourAngle(latitude, decl, method.fajrAngle) / 15.0
        val asrAlt = -Math.toDegrees(atan(1.0 / (asrJuristic.factor + tan(Math.toRadians(abs(latitude - decl))))))
        val asrOffset = hourAngle(latitude, decl, asrAlt) / 15.0

        val fajrHours = dhuhrUtc - fajrOffset
        val sunriseHours = dhuhrUtc - sunriseOffset
        val dhuhrHours = dhuhrUtc + (2.0 / 60.0) // +2 min safety
        val asrHours = dhuhrUtc + asrOffset
        val maghribHours = dhuhrUtc + sunriseOffset
        val ishaHours = if (method.ishaIntervalMinutes != null) {
            maghribHours + method.ishaIntervalMinutes / 60.0
        } else {
            val ishaOffset = hourAngle(latitude, decl, method.ishaAngle) / 15.0
            dhuhrUtc + ishaOffset
        }

        val imsakHours = fajrHours - (10.0 / 60.0)

        // Night duration from Maghrib to next Fajr
        val nightDuration = ((fajrHours + 24.0) - maghribHours).let { if (it > 24.0) it - 24.0 else it }
        val lastThirdHours = (maghribHours + nightDuration * (2.0 / 3.0)) % 24.0

        val fajrMin = toDayMinutes(fajrHours)
        val sunriseMin = toDayMinutes(sunriseHours)
        val dhuhrMin = toDayMinutes(dhuhrHours)
        val asrMin = toDayMinutes(asrHours)
        val maghribMin = toDayMinutes(maghribHours)
        val ishaMin = toDayMinutes(ishaHours)

        return DailyPrayerTimes(
            date = date,
            imsak = formatTime(imsakHours),
            fajr = formatTime(fajrHours),
            sunrise = formatTime(sunriseHours),
            dhuhr = formatTime(dhuhrHours),
            asr = formatTime(asrHours),
            maghrib = formatTime(maghribHours),
            isha = formatTime(ishaHours),
            lastThird = formatTime(lastThirdHours),
            fajrMinutes = fajrMin,
            sunriseMinutes = sunriseMin,
            dhuhrMinutes = dhuhrMin,
            asrMinutes = asrMin,
            maghribMinutes = maghribMin,
            ishaMinutes = ishaMin
        )
    }

    fun getNextPrayer(
        now: ZonedDateTime,
        times: DailyPrayerTimes,
        tomorrowTimes: DailyPrayerTimes
    ): NextPrayerInfo {
        val currentSec = now.hour * 3600 + now.minute * 60 + now.second
        val schedule = listOf(
            Triple("fajr", "الفجر", times.fajrMinutes * 60 to times.fajr),
            Triple("sunrise", "الشروق", times.sunriseMinutes * 60 to times.sunrise),
            Triple("dhuhr", "الظهر", times.dhuhrMinutes * 60 to times.dhuhr),
            Triple("asr", "العصر", times.asrMinutes * 60 to times.asr),
            Triple("maghrib", "المغرب", times.maghribMinutes * 60 to times.maghrib),
            Triple("isha", "العشاء", times.ishaMinutes * 60 to times.isha)
        )
        for ((key, name, pair) in schedule) {
            if (pair.first > currentSec) {
                val diff = pair.first - currentSec
                return NextPrayerInfo(
                    key = key,
                    nameAr = name,
                    timeFormatted = pair.second,
                    remainingHours = diff / 3600,
                    remainingMinutes = (diff % 3600) / 60,
                    remainingSeconds = diff % 60
                )
            }
        }
        val diff = (24 * 3600 - currentSec) + tomorrowTimes.fajrMinutes * 60
        return NextPrayerInfo(
            key = "fajr",
            nameAr = "الفجر",
            timeFormatted = tomorrowTimes.fajr,
            remainingHours = diff / 3600,
            remainingMinutes = (diff % 3600) / 60,
            remainingSeconds = diff % 60
        )
    }

    fun generateRamadanSchedule(
        hijriYear: Int,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        method: CalculationMethod,
        dayOffset: Int = 0
    ): List<RamadanDaySchedule> {
        val startGreg = HijriCalendarHelper.hijriToGregorian(hijriYear, 9, 1).plusDays(dayOffset.toLong())
        return (1..30).map { day ->
            val gDate = startGreg.plusDays((day - 1).toLong())
            val pt = calculate(gDate, latitude, longitude, timeZoneId, method)
            RamadanDaySchedule(
                day = day,
                gregorianDate = gDate,
                imsak = pt.imsak,
                fajr = pt.fajr,
                maghrib = pt.maghrib
            )
        }
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = Math.toDegrees(atan2(cos(Math.toRadians(e)) * sin(Math.toRadians(l)), cos(Math.toRadians(l)))) / 15.0
        val raFixed = fixHour(ra)
        val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        val eqt = q / 15.0 - raFixed
        return decl to eqt
    }

    private fun hourAngle(lat: Double, decl: Double, angle: Double): Double {
        val cosH = (-sin(Math.toRadians(angle)) - sin(Math.toRadians(lat)) * sin(Math.toRadians(decl))) /
            (cos(Math.toRadians(lat)) * cos(Math.toRadians(decl)))
        val clamped = cosH.coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(clamped))
    }

    private fun fixAngle(a: Double): Double = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(h: Double): Double = ((h % 24.0) + 24.0) % 24.0

    private fun toDayMinutes(hours: Double): Int {
        val total = (fixHour(hours) * 60.0).roundToInt() % (24 * 60)
        return total
    }

    private fun formatTime(hours: Double): String {
        val totalMinutes = toDayMinutes(hours)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return "%02d:%02d".format(h, m)
    }
}
