package com.islamencyclopedia.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.AyahEntity
import com.islamencyclopedia.app.data.db.DhikrEntity
import com.islamencyclopedia.app.data.db.HadithEntity
import com.islamencyclopedia.app.data.db.LearningLessonEntity
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.domain.*
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class HomeSectionItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val route: String
)

@Composable
fun HomeScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val surahs by app.repository.observeSurahs().collectAsState(initial = emptyList())
    val lessons by app.repository.observeLessons().collectAsState(initial = emptyList())
    val adhkarList by app.repository.observeAdhkar().collectAsState(initial = emptyList())

    var dailyAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var dailyHadith by remember { mutableStateOf<HadithEntity?>(null) }
    var dailyDhikr by remember { mutableStateOf<DhikrEntity?>(null) }
    var now by remember { mutableStateOf(ZonedDateTime.now(runCatching { ZoneId.of(prefs.timeZoneId) }.getOrDefault(ZoneId.systemDefault()))) }

    LaunchedEffect(prefs.timeZoneId) {
        val zone = runCatching { ZoneId.of(prefs.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
        while (true) {
            now = ZonedDateTime.now(zone)
            delay(1000L)
        }
    }

    LaunchedEffect(Unit) {
        val daySeed = LocalDate.now().dayOfYear
        val curatedAyahIds = listOf(255, 286, 201, 152, 153, 186, 527, 1732, 2328, 3960, 4111, 5604, 6222, 6080)
        dailyAyah = app.repository.getAyahByGlobalId(curatedAyahIds[daySeed % curatedAyahIds.size])
        val nawawi = app.repository.getHadithsByCollection("ara-nawawi")
        if (nawawi.isNotEmpty()) dailyHadith = nawawi[daySeed % nawawi.size]
    }

    LaunchedEffect(adhkarList) {
        if (adhkarList.isNotEmpty()) {
            dailyDhikr = adhkarList[LocalDate.now().dayOfYear % adhkarList.size]
        }
    }

    val method = remember(prefs.calculationMethod) { CalculationMethod.fromId(prefs.calculationMethod) }
    val asr = remember(prefs.asrJuristic) { AsrJuristic.fromId(prefs.asrJuristic) }
    val todayTimes = remember(now.toLocalDate(), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr) {
        PrayerTimeCalculator.calculate(now.toLocalDate(), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr)
    }
    val tomorrowTimes = remember(now.toLocalDate(), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr) {
        PrayerTimeCalculator.calculate(now.toLocalDate().plusDays(1), prefs.latitude, prefs.longitude, prefs.timeZoneId, method, asr)
    }
    val nextPrayer = PrayerTimeCalculator.getNextPrayer(now, todayTimes, tomorrowTimes)
    val hijriDate = remember(now.toLocalDate(), prefs.hijriOffset) {
        HijriCalendarHelper.gregorianToHijri(now.toLocalDate(), prefs.hijriOffset)
    }
    val gregFormatted = remember(now.toLocalDate(), prefs.language) {
        val loc = when (prefs.language) {
            "fr" -> Locale.FRENCH
            "en" -> Locale.ENGLISH
            else -> Locale("ar")
        }
        now.toLocalDate().format(DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy", loc))
    }
    val lastSurahName = surahs.firstOrNull { it.number == prefs.lastReadSurah }?.nameArabic ?: "سورة الفاتحة"

    val sectionItems = listOf(
        HomeSectionItem(strings.secQuran, Icons.AutoMirrored.Filled.MenuBook, EmeraldPrimary, "quran_tab"),
        HomeSectionItem(strings.secAqeedah, Icons.Default.AutoAwesome, Color(0xFF0E6B5E), "aqeedah"),
        HomeSectionItem(strings.secLearnIslam, Icons.Default.School, Color(0xFFB3861E), "learn"),
        HomeSectionItem(strings.secHadith, Icons.Default.FormatQuote, Color(0xFF1F5D4F), "hadith/ara-nawawi"),
        HomeSectionItem(strings.secFiqh, Icons.Default.Balance, Color(0xFF3E6B48), "fiqh"),
        HomeSectionItem(strings.secSeerah, Icons.Default.Mosque, Color(0xFF8C6920), "seerah"),
        HomeSectionItem(strings.secProphets, Icons.Default.HistoryEdu, Color(0xFF0D5C46), "prophets"),
        HomeSectionItem(strings.secHistory, Icons.Default.AccountBalance, Color(0xFF5A4E2A), "history"),
        HomeSectionItem(strings.secAdhkar, Icons.Default.SelfImprovement, Color(0xFF16795A), "adhkar/morning"),
        HomeSectionItem(strings.secPrayerTimes, Icons.Default.AccessTimeFilled, Color(0xFF084B39), "prayer"),
        HomeSectionItem(strings.secQa, Icons.Default.QuestionAnswer, Color(0xFF9C721A), "qa"),
        HomeSectionItem(strings.secQuiz, Icons.Default.Quiz, Color(0xFF186A54), "quiz")
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Luxury Emerald Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(EmeraldDeep, EmeraldPrimary)),
                        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                IslamicGeometricBackground(
                    modifier = Modifier.matchParentSize(),
                    lineColor = GoldLight.copy(alpha = 0.14f)
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IslamicStarEmblem(size = 44.dp, tint = GoldLight)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.welcomeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldLight
                                )
                            }
                        }
                        IconButton(
                            onClick = { onNavigate("favorites") },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = strings.favorites, tint = GoldLight)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Hijri & Gregorian Date Pill
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (prefs.language) {
                                    "en" -> hijriDate.formatEnglish()
                                    "fr" -> hijriDate.formatFrench()
                                    else -> hijriDate.formatArabic()
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldLight
                            )
                            Text(
                                text = gregFormatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Next Prayer Countdown Card
                    Surface(
                        onClick = { onNavigate("prayer") },
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${strings.nextPrayer} • ${prefs.cityName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${nextPrayer.nameAr} — ${nextPrayer.timeFormatted}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                            }
                            Surface(
                                color = GoldAccent,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "%02d:%02d:%02d".format(
                                        nextPrayer.remainingHours,
                                        nextPrayer.remainingMinutes,
                                        nextPrayer.remainingSeconds
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A1402)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Prominent Search Bar
                    Surface(
                        onClick = { onNavigate("search") },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.searchHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Continue Reading Quran Card
        item {
            Spacer(modifier = Modifier.height(14.dp))
            LuxuryCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                borderColor = GoldAccent.copy(alpha = 0.6f),
                onClick = { onNavigate("surah/${prefs.lastReadSurah}/${prefs.lastReadAyah}") }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = EmeraldPrimary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(strings.continueReading, style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                            Text(
                                text = "$lastSurahName — آية ${prefs.lastReadAyah}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = EmeraldPrimary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LuxuryCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                borderColor = EmeraldPrimary.copy(alpha = 0.65f),
                onClick = { onNavigate("warsh_mushaf/${prefs.lastWarshPage}") }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GoldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoStories, contentDescription = null, tint = GoldAccent)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("مصحف التجويد الملوّن (ورش)", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                text = "604 صفحة • ألوان التجويد ومعاني الكلمات • صفحة ${prefs.lastWarshPage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = GoldAccent)
                }
            }
        }

        // 12 Sections Quick Grid
        item {
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = strings.allSections,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                sectionItems.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            SectionTile(
                                title = item.title,
                                icon = item.icon,
                                accent = item.color,
                                onClick = { onNavigate(item.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Daily Verse
        dailyAyah?.let { ayah ->
            val sName = surahs.firstOrNull { it.number == ayah.surahNumber }?.nameArabic ?: "سورة ${ayah.surahNumber}"
            item {
                Spacer(modifier = Modifier.height(18.dp))
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigate("surah/${ayah.surahNumber}/${ayah.ayahNumber}") }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.verseOfDay, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                            ActionIconRow(
                                onCopy = { copyText(context, "آية", "${ayah.textUthmani} [$sName: ${ayah.ayahNumber}]") },
                                onShare = { shareText(context, "${ayah.textUthmani}\n[$sName: ${ayah.ayahNumber}]\n— موسوعة الإسلام الشاملة") }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ayah.textUthmani,
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 36.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SourceBadge("$sName — آية ${ayah.ayahNumber}")
                    }
                }
            }
        }

        // Daily Hadith
        dailyHadith?.let { h ->
            item {
                Spacer(modifier = Modifier.height(12.dp))
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigate("hadith/ara-nawawi") }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.hadithOfDay, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                            ActionIconRow(
                                onCopy = { copyText(context, "حديث", "${h.textArabic}\n${h.referenceText}") },
                                onShare = { shareText(context, "${h.textArabic}\n— ${h.referenceText}\n(موسوعة الإسلام الشاملة)") }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = h.textArabic,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SourceBadge("${h.referenceText} • ${h.gradeArabic}")
                    }
                }
            }
        }

        // Daily Dhikr
        dailyDhikr?.let { d ->
            item {
                Spacer(modifier = Modifier.height(12.dp))
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigate("adhkar/${d.categoryKey}") }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.dhikrOfDay, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                            ActionIconRow(
                                onCopy = { copyText(context, "ذكر", "${d.textArabic}\n${d.sourceReference}") },
                                onShare = { shareText(context, "${d.titleArabic}\n${d.textArabic}\n— ${d.sourceReference}") }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(d.titleArabic, style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(d.textArabic, style = MaterialTheme.typography.bodyLarge, fontFamily = AmiriFontFamily, fontSize = 19.sp, lineHeight = 32.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        SourceBadge("${d.sourceReference} • التكرار: ${d.repeatCount}")
                    }
                }
            }
        }

        // Daily Lessons Horizontal Strip
        if (lessons.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.dailyLessons, style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { onNavigate("learn") }) {
                        Text("عرض الكل", color = EmeraldPrimary)
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(lessons.take(6), key = { it.id }) { lesson: LearningLessonEntity ->
                        LuxuryCard(
                            modifier = Modifier.width(230.dp),
                            onClick = { onNavigate("learn") }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = "المستوى ${lesson.levelNumber} • ${lesson.durationMinutes} د",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = lesson.titleArabic,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = lesson.objectivesArabic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
