package com.islamencyclopedia.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.notifications.ReminderScheduler
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.domain.*
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

@Composable
fun WorshipHubScreen(onNavigate: (String) -> Unit) {
    val strings = LocalAppStrings.current
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = strings.navWorship, subtitle = "المواقيت والقبلة والأذكار والتقويم")
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                WorshipTileCard("مواقيت الصلاة والأذان", "الصلوات الخمس، الإمساك، الثلث الأخير، وتنبيهات الأذان", Icons.Default.AccessTimeFilled) {
                    onNavigate("prayer")
                }
            }
            item {
                WorshipTileCard("الأذكار والأدعية اليومية", "الصباح والمساء والصلاة والنوم والسفر وأدعية القرآن والسنة", Icons.Default.SelfImprovement) {
                    onNavigate("adhkar/morning")
                }
            }
            item {
                WorshipTileCard("المسبحة الإلكترونية", "عداد التسبيح مع حفظ التقدم واهتزاز لمسي", Icons.Default.TouchApp) {
                    onNavigate("adhkar/tasbih")
                }
            }
            item {
                WorshipTileCard("القبلة والتقويم الهجري ورمضان", "بوصلة القبلة، مناسبات العام، وجدول رمضان 30 يوماً", Icons.Default.Explore) {
                    onNavigate("prayer")
                }
            }
        }
    }
}

@Composable
private fun WorshipTileCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    LuxuryCard(onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(EmeraldContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = EmeraldPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = GoldAccent)
        }
    }
}

@Composable
fun PrayerTimesScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var showCityPicker by remember { mutableStateOf(false) }
    var showMethodPicker by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(ZonedDateTime.now(runCatching { ZoneId.of(prefs.timeZoneId) }.getOrDefault(ZoneId.systemDefault()))) }

    LaunchedEffect(prefs.timeZoneId) {
        val zone = runCatching { ZoneId.of(prefs.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        while (true) {
            now = ZonedDateTime.now(zone)
            delay(1000L)
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            ReminderScheduler.scheduleFromPrefs(context, prefs)
            Toast.makeText(context, "تم تفعيل تنبيهات الأذان", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "يرجى منح إذن الإشعارات لتنبيهات الأذان", Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("MissingPermission")
    fun detectGpsLocation() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        if (loc != null) {
            val tz = TimeZone.getDefault().id
            scope.launch {
                app.prefs.setLocation("موقعي الحالي", loc.latitude, loc.longitude, tz)
                Toast.makeText(context, "تم تحديث الموقع الجغرافي بنجاح", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "تعذر قراءة GPS الآن — اختر مدينتك من القائمة", Toast.LENGTH_SHORT).show()
            showCityPicker = true
        }
    }

    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res[Manifest.permission.ACCESS_FINE_LOCATION] == true || res[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            detectGpsLocation()
        } else {
            Toast.makeText(context, "يمكنك اختيار مدينتك يدوياً من القائمة", Toast.LENGTH_SHORT).show()
            showCityPicker = true
        }
    }

    val method = CalculationMethod.fromId(prefs.calculationMethod)
    val asr = AsrJuristic.fromId(prefs.asrJuristic)
    val times = remember(now.toLocalDate(), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr) {
        PrayerTimeCalculator.calculate(now.toLocalDate(), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr)
    }
    val tomorrowTimes = remember(now.toLocalDate(), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr) {
        PrayerTimeCalculator.calculate(now.toLocalDate().plusDays(1), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr)
    }
    val nextPrayer = PrayerTimeCalculator.getNextPrayer(now, times, tomorrowTimes)
    val hijri = HijriCalendarHelper.gregorianToHijri(now.toLocalDate(), prefs.hijriOffset)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(
            title = "مواقيت الصلاة والقبلة",
            subtitle = "${prefs.cityName} • ${hijri.formatArabic()}",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showCityPicker = true }) { Icon(Icons.Default.LocationCity, "اختيار المدينة") }
                IconButton(onClick = {
                    val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (hasLoc) detectGpsLocation()
                    else locLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }) { Icon(Icons.Default.MyLocation, "تحديد الموقع") }
            }
        )

        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("المواقيت") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("القبلة") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("الهجري ورمضان") })
        }

        when (tab) {
            0 -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    LuxuryCard(borderColor = GoldAccent) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الصلاة القادمة", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                            Text("${nextPrayer.nameAr} — ${nextPrayer.timeFormatted}", style = MaterialTheme.typography.headlineLarge, color = EmeraldPrimary)
                            Text(
                                "المتبقي: %02d:%02d:%02d".format(nextPrayer.remainingHours, nextPrayer.remainingMinutes, nextPrayer.remainingSeconds),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { showCityPicker = true }) { Text(prefs.cityName) }
                                OutlinedButton(onClick = { showMethodPicker = true }) { Text(method.labelAr, maxLines = 1) }
                            }
                        }
                    }
                }

                val rows = listOf(
                    Triple("imsak", "الإمساك", times.imsak to null),
                    Triple("fajr", "الفجر", times.fajr to prefs.notifyFajr),
                    Triple("sunrise", "الشروق", times.sunrise to null),
                    Triple("dhuhr", "الظهر", times.dhuhr to prefs.notifyDhuhr),
                    Triple("asr", "العصر", times.asr to prefs.notifyAsr),
                    Triple("maghrib", "المغرب", times.maghrib to prefs.notifyMaghrib),
                    Triple("isha", "العشاء", times.isha to prefs.notifyIsha),
                    Triple("last_third", "الثلث الأخير من الليل", times.lastThird to null)
                )
                items(rows) { (key, label, pair) ->
                    val isNext = nextPrayer.key == key
                    LuxuryCard(borderColor = if (isNext) EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(label, style = MaterialTheme.typography.titleMedium, color = if (isNext) EmeraldPrimary else MaterialTheme.colorScheme.onSurface)
                                if (isNext) Text("الصلاة القادمة", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(pair.first, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                pair.second?.let { enabled ->
                                    Spacer(Modifier.width(8.dp))
                                    IconButton(onClick = {
                                        if (!enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        scope.launch {
                                            app.prefs.setPrayerNotification(key, !enabled)
                                            ReminderScheduler.scheduleFromPrefs(context, prefs)
                                        }
                                    }) {
                                        Icon(
                                            if (enabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                            contentDescription = "تنبيه الأذان",
                                            tint = if (enabled) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> QiblaCompassTab(prefs.cityName, prefs.latitude, prefs.longitude)

            2 -> RamadanAndHijriTab(app, prefs, hijri, method)
        }
    }

    if (showCityPicker) {
        var citySearch by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = { Text("اختر المدينة") },
            text = {
                Column(Modifier.heightIn(max = 380.dp)) {
                    OutlinedTextField(
                        value = citySearch,
                        onValueChange = { citySearch = it },
                        placeholder = { Text("ابحث باسم المدينة أو الدولة...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val matches = PrayerTimeCalculator.CITIES.filter {
                        citySearch.isBlank() || it.nameAr.contains(citySearch) || it.countryAr.contains(citySearch) ||
                            it.nameEn.contains(citySearch, ignoreCase = true)
                    }
                    LazyColumn {
                        items(matches) { c ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    scope.launch {
                                        app.prefs.setLocation(c.nameAr, c.latitude, c.longitude, c.timeZoneId)
                                        showCityPicker = false
                                    }
                                }.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(c.nameAr, style = MaterialTheme.typography.titleMedium)
                                Text(c.countryAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCityPicker = false }) { Text("إغلاق") } }
        )
    }

    if (showMethodPicker) {
        AlertDialog(
            onDismissRequest = { showMethodPicker = false },
            title = { Text("طريقة حساب المواقيت") },
            text = {
                Column {
                    CalculationMethod.entries.forEach { m ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    app.prefs.setCalculationMethod(m.id)
                                    showMethodPicker = false
                                }
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = prefs.calculationMethod == m.id, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(m.labelAr)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMethodPicker = false }) { Text("إغلاق") } }
        )
    }
}

@Composable
private fun QiblaCompassTab(cityName: String, lat: Double, lon: Double) {
    val context = LocalContext.current
    val qibla = remember(lat, lon) { QiblaCalculator.calculate(lat, lon) }
    var azimuth by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotSensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rotMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    val orient = FloatArray(3)
                    SensorManager.getOrientation(rotMatrix, orient)
                    val deg = Math.toDegrees(orient[0].toDouble()).toFloat()
                    azimuth = (deg + 360f) % 360f
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("اتجاه القبلة من $cityName", style = MaterialTheme.typography.headlineMedium, color = EmeraldPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "الزاوية: ${qibla.bearingDegrees.toInt()}° (${QiblaCalculator.directionLabelArabic(qibla.bearingDegrees)}) • المسافة: ${qibla.distanceKm.toInt()} كم",
            style = MaterialTheme.typography.bodyMedium,
            color = GoldAccent
        )
        Spacer(Modifier.height(24.dp))

        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 10f
                drawCircle(color = EmeraldPrimary.copy(alpha = 0.08f), radius = r)
                drawCircle(color = GoldAccent, radius = r, style = Stroke(width = 6f))
                drawCircle(color = EmeraldPrimary.copy(alpha = 0.35f), radius = r - 24f, style = Stroke(width = 2f))

                // Cardinal ticks rotated against device azimuth
                rotate(-azimuth, pivot = c) {
                    for (i in 0 until 12) {
                        rotate(i * 30f, pivot = c) {
                            drawLine(
                                color = if (i == 0) Color(0xFFB3261E) else EmeraldPrimary.copy(alpha = 0.6f),
                                start = Offset(c.x, c.y - r + 8f),
                                end = Offset(c.x, c.y - r + if (i % 3 == 0) 28f else 18f),
                                strokeWidth = if (i % 3 == 0) 5f else 2f
                            )
                        }
                    }
                    // Qibla needle
                    rotate(qibla.bearingDegrees.toFloat(), pivot = c) {
                        val path = Path().apply {
                            moveTo(c.x, c.y - r + 26f)
                            lineTo(c.x - 18f, c.y + 18f)
                            lineTo(c.x, c.y + 6f)
                            lineTo(c.x + 18f, c.y + 18f)
                            close()
                        }
                        drawPath(path, EmeraldPrimary)
                        drawCircle(color = GoldAccent, radius = 14f, center = Offset(c.x, c.y - r + 42f))
                    }
                }
                drawCircle(color = GoldAccent, radius = 10f, center = c)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (hasSensor) "أدِر الهاتف أفقياً حتى يشير السهم الأخضر والذهبي للأعلى نحو الكعبة المشرفة."
            else "هذا الجهاز لا يحتوي على مستشعر بوصلة — اتجه بزاوية ${qibla.bearingDegrees.toInt()}° من الشمال الحقيقي (${QiblaCalculator.directionLabelArabic(qibla.bearingDegrees)}).",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RamadanAndHijriTab(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    hijri: HijriDate,
    method: CalculationMethod
) {
    val scope = rememberCoroutineScope()
    val ramadanYear = if (hijri.month > 9) hijri.year + 1 else hijri.year
    val schedule = remember(ramadanYear, prefs.latitude, prefs.longitude, prefs.timeZoneId, method, prefs.hijriOffset) {
        PrayerTimeCalculator.generateRamadanSchedule(ramadanYear, prefs.latitude, prefs.longitude, prefs.timeZoneId, method, prefs.hijriOffset)
    }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            LuxuryCard(borderColor = GoldAccent) {
                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(hijri.formatArabic(), style = MaterialTheme.typography.headlineMedium, color = EmeraldPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تصحيح الهجري:", style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { scope.launch { app.prefs.setHijriOffset(prefs.hijriOffset - 1) } }) {
                            Icon(Icons.Default.RemoveCircleOutline, "نقص يوم")
                        }
                        Text("${prefs.hijriOffset} يوم", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                        IconButton(onClick = { scope.launch { app.prefs.setHijriOffset(prefs.hijriOffset + 1) } }) {
                            Icon(Icons.Default.AddCircleOutline, "زيادة يوم")
                        }
                    }
                }
            }
        }
        item {
            Text("المناسبات الإسلامية السنوية", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary)
        }
        items(HijriCalendarHelper.ISLAMIC_EVENTS) { ev ->
            LuxuryCard {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            "${ev.day} ${HijriCalendarHelper.MONTHS_AR[ev.month - 1]}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldDeep,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(ev.titleAr, style = MaterialTheme.typography.titleSmall)
                        Text(ev.descriptionAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("إمساكية رمضان $ramadanYear هـ — ${prefs.cityName}", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth().background(EmeraldPrimary, RoundedCornerShape(8.dp)).padding(vertical = 8.dp, horizontal = 12.dp)) {
                Text("اليوم", Modifier.weight(0.7f), color = Color.White, style = MaterialTheme.typography.labelMedium)
                Text("الميلادي", Modifier.weight(1.3f), color = Color.White, style = MaterialTheme.typography.labelMedium)
                Text("الإمساك", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                Text("الفجر", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                Text("الإفطار", Modifier.weight(1f), color = GoldLight, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
        items(schedule, key = { it.day }) { d ->
            Row(
                Modifier.fillMaxWidth()
                    .background(if (d.day % 2 == 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else Color.Transparent)
                    .padding(vertical = 7.dp, horizontal = 12.dp)
            ) {
                Text("${d.day}", Modifier.weight(0.7f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text("${d.gregorianDate.dayOfMonth}/${d.gregorianDate.monthValue}", Modifier.weight(1.3f), style = MaterialTheme.typography.bodySmall)
                Text(d.imsak, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                Text(d.fajr, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                Text(d.maghrib, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun AdhkarScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    initialCategory: String = "morning",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val adhkar by app.repository.observeAdhkar().collectAsState(initial = emptyList())

    var selectedCat by remember { mutableStateOf(initialCategory) }
    val counts = remember { mutableStateMapOf<Int, Int>() }

    val cats = listOf(
        "tasbih" to "المسبحة الإلكترونية",
        "morning" to "الصباح",
        "evening" to "المساء",
        "prayer" to "الصلاة",
        "sleep" to "النوم",
        "quran_duas" to "أدعية القرآن",
        "sunnah_duas" to "أدعية السنة",
        "travel_food" to "السفر والطعام"
    )

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "الأذكار والأدعية", subtitle = "حصن المسلم والمسبحة الإلكترونية", onBack = onBack)

        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cats) { (key, label) ->
                FilterChip(selected = selectedCat == key, onClick = { selectedCat = key }, label = { Text(label) })
            }
        }

        if (selectedCat == "tasbih") {
            val presets = listOf("سبحان الله", "الحمد لله", "الله أكبر", "لا إله إلا الله", "أستغفر الله", "اللهم صل وسلم على نبينا محمد")
            Column(
                Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets) { p ->
                            FilterChip(
                                selected = prefs.tasbihPreset == p,
                                onClick = {
                                    scope.launch { app.prefs.updateTasbih(0, prefs.tasbihTotalLifetime, prefs.tasbihTarget, p) }
                                },
                                label = { Text(p) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("الهدف: ${prefs.tasbihTarget} • الإجمالي المحفوظ: ${prefs.tasbihTotalLifetime}", style = MaterialTheme.typography.bodySmall, color = GoldAccent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(33, 99, 100, 1000).forEach { t ->
                            FilterChip(
                                selected = prefs.tasbihTarget == t,
                                onClick = { scope.launch { app.prefs.updateTasbih(prefs.tasbihCount, prefs.tasbihTotalLifetime, t, prefs.tasbihPreset) } },
                                label = { Text("$t") }
                            )
                        }
                    }
                }

                Box(
                    Modifier
                        .size(220.dp)
                        .clip(CircleShape)
                        .background(EmeraldPrimary)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val newCount = prefs.tasbihCount + 1
                            val newTotal = prefs.tasbihTotalLifetime + 1
                            scope.launch {
                                app.prefs.updateTasbih(newCount, newTotal, prefs.tasbihTarget, prefs.tasbihPreset)
                                app.repository.unlockDhikrAchievementIfEligible(newTotal)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${prefs.tasbihCount}", fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(prefs.tasbihPreset, style = MaterialTheme.typography.titleMedium, color = GoldLight, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }

                OutlinedButton(onClick = {
                    scope.launch { app.prefs.updateTasbih(0, prefs.tasbihTotalLifetime, prefs.tasbihTarget, prefs.tasbihPreset) }
                }) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(6.dp))
                    Text("تصفير العداد الحالي")
                }
            }
        } else {
            val filtered = adhkar.filter { it.categoryKey == selectedCat }
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { d ->
                    val current = counts[d.id] ?: 0
                    val done = current >= d.repeatCount
                    LuxuryCard(
                        borderColor = if (done) EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        onClick = {
                            if (!done) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                counts[d.id] = current + 1
                            }
                        }
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(d.titleArabic, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, modifier = Modifier.weight(1f))
                                ActionIconRow(
                                    onCopy = { copyText(context, d.titleArabic, "${d.textArabic}\n(${d.sourceReference})") },
                                    onShare = { shareText(context, "${d.titleArabic}\n${d.textArabic}\n— ${d.sourceReference}") }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(d.textArabic, fontFamily = AmiriFontFamily, fontSize = 20.sp, lineHeight = 34.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("الفضل: ${d.virtueArabic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SourceBadge(d.sourceReference)
                                Surface(
                                    color = if (done) EmeraldPrimary else GoldContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        if (done) "مكتمل (${d.repeatCount})" else "$current / ${d.repeatCount}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (done) Color.White else GoldAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
