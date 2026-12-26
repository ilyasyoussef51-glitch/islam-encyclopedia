package com.islamencyclopedia.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.AsbabNuzulEntity
import com.islamencyclopedia.app.data.db.AyahEntity
import com.islamencyclopedia.app.data.db.SurahEntity
import com.islamencyclopedia.app.data.db.WarshAyahEntity
import com.islamencyclopedia.app.data.download.IslamicCatalog
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.domain.LocalAppStrings
import com.islamencyclopedia.app.domain.WarshTajweedColorizer
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
private fun isAppDarkTheme(themeMode: String): Boolean = when (themeMode) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
}

@Composable
private fun RiwayahSwitcher(
    selectedRiwayah: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
    ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("warsh" to "ورش عن نافع", "hafs" to "حفص عن عاصم").forEach { (key, label) ->
                val selected = selectedRiwayah == key
                Surface(
                    onClick = { onSelect(key) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) EmeraldPrimary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selected) {
                            Icon(Icons.Default.Verified, null, tint = GoldLight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private fun cleanWarshTrailingDigits(text: String): String {
    return text.replace(Regex("[\\u00a0\\s]*[\\u0660-\\u0669]+$"), "").trim()
}

private fun mapWarshAyahToHafsTafsirNumber(surahNumber: Int, warshAyahNumber: Int): Int {
    return if (surahNumber == 1) (warshAyahNumber + 1).coerceAtMost(7) else warshAyahNumber
}

private fun extractWordMeaningsFromGharib(raw: String): List<Pair<String, String>> {
    val result = mutableListOf<Pair<String, String>>()
    // Matches {word}: meaning OR «word»: meaning
    val braceRegex = Regex("[{﴿«]([^}﴾»]{2,28})[}﴾»]\\s*[:：]\\s*([^.؛\\n]{3,65})")
    for (m in braceRegex.findAll(raw)) {
        val term = m.groupValues[1].trim()
        val meaning = m.groupValues[2].trim().trimEnd('،', ',', ':')
        if (term.isNotEmpty() && meaning.isNotEmpty() && term.all { !it.isDigit() }) {
            result.add(term to meaning)
        }
        if (result.size >= 4) break
    }
    return result
}

private fun approximateHizbForPage(page: Int): Int {
    return (((page - 1) * 60) / 604 + 1).coerceIn(1, 60)
}

@Composable
fun QuranHomeScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    onOpenSurah: (Int, Int) -> Unit,
    onOpenWarshMushaf: (Int) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isDark = isAppDarkTheme(prefs.themeMode)
    val surahs by app.repository.observeSurahs().collectAsState(initial = emptyList())
    val bookmarks by app.repository.observeBookmarks().collectAsState(initial = emptyList())
    val quranBookmarks = bookmarks.filter { it.itemType == "ayah" || it.itemType == "warsh_page" }
    val isWarsh = prefs.quranRiwayah == "warsh"

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var hafsResults by remember { mutableStateOf<List<AyahEntity>>(emptyList()) }
    var warshResults by remember { mutableStateOf<List<WarshAyahEntity>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery, isWarsh) {
        if (searchQuery.trim().length >= 2) {
            isSearching = true
            if (isWarsh) {
                warshResults = app.repository.searchWarshAyahs(searchQuery.trim())
                hafsResults = emptyList()
            } else {
                hafsResults = app.repository.searchAyahs(searchQuery.trim())
                warshResults = emptyList()
            }
            isSearching = false
        } else {
            hafsResults = emptyList()
            warshResults = emptyList()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(
            title = strings.secQuran,
            subtitle = if (isWarsh) "مصحف التجويد الملوّن — ورش عن نافع (604 صفحة)"
            else "برواية حفص عن عاصم — 114 سورة / 6,236 آية"
        )

        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            RiwayahSwitcher(
                selectedRiwayah = prefs.quranRiwayah,
                onSelect = { r -> scope.launch { app.prefs.setQuranRiwayah(r) } }
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (isWarsh) "ابحث في مصحف ورش عن آية..." else "ابحث عن سورة أو آية...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EmeraldPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (searchQuery.trim().length >= 2) {
            val surahMap = surahs.associateBy { it.number }
            if (isSearching) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isWarsh) {
                        item {
                            Text("نتائج البحث في مصحف ورش (${warshResults.size})", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                        }
                        items(warshResults, key = { it.id }) { a ->
                            val sName = surahMap[a.surahNumber]?.nameArabic ?: "سورة ${a.surahNumber}"
                            val styled = remember(a.textWarsh, isDark, prefs.tajweedColorsEnabled) {
                                WarshTajweedColorizer.colorize(a.textWarsh, isDark, prefs.tajweedColorsEnabled)
                            }
                            LuxuryCard(onClick = { onOpenWarshMushaf(a.page) }) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("$sName — آية ${a.ayahNumber} • صفحة ${a.page}", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                    Spacer(Modifier.height(4.dp))
                                    Text(styled, fontFamily = WarshFontFamily, fontSize = 21.sp, lineHeight = 36.sp)
                                }
                            }
                        }
                        if (warshResults.isEmpty()) item { Text("لم يتم العثور على آيات مطابقة في رواية ورش.", modifier = Modifier.padding(24.dp)) }
                    } else {
                        item {
                            Text("نتائج البحث في الآيات (${hafsResults.size})", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                        }
                        items(hafsResults, key = { it.id }) { a ->
                            val sName = surahMap[a.surahNumber]?.nameArabic ?: "سورة ${a.surahNumber}"
                            LuxuryCard(onClick = { onOpenSurah(a.surahNumber, a.ayahNumber) }) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("$sName — آية ${a.ayahNumber}", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                    Spacer(Modifier.height(4.dp))
                                    Text(a.textUthmani, fontFamily = AmiriFontFamily, fontSize = 20.sp, lineHeight = 34.sp)
                                }
                            }
                        }
                        if (hafsResults.isEmpty()) item { Text("لم يتم العثور على آيات مطابقة.", modifier = Modifier.padding(24.dp)) }
                    }
                }
            }
        } else {
            TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("السور") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(if (isWarsh) "الصفحات (604)" else "الأجزاء") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("العلامات (${quranBookmarks.size})") })
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isWarsh) {
                        item {
                            Surface(
                                onClick = { onOpenWarshMushaf(prefs.lastWarshPage) },
                                shape = RoundedCornerShape(16.dp),
                                color = MushafGreenBorder,
                                border = BorderStroke(1.5.dp, MushafGoldTrim),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.AutoStories, null, tint = MushafGoldSoft, modifier = Modifier.size(34.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text("مصحف التجويد الملوّن (ورش)", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                            Text("604 صفحة بإطار مزخرف ومعاني الكلمات • صفحة ${prefs.lastWarshPage}", style = MaterialTheme.typography.bodySmall, color = MushafGoldSoft)
                                        }
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MushafGoldSoft)
                                }
                            }
                        }
                    }
                    item {
                        LuxuryCard(
                            borderColor = GoldAccent.copy(alpha = 0.7f),
                            onClick = { onOpenSurah(prefs.lastReadSurah, prefs.lastReadAyah) }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Bookmark, null, tint = GoldAccent)
                                    Spacer(Modifier.width(10.dp))
                                    val ls = surahs.firstOrNull { it.number == prefs.lastReadSurah }?.nameArabic ?: "الفاتحة"
                                    Text("آخر قراءة: $ls — آية ${prefs.lastReadAyah}", style = MaterialTheme.typography.titleMedium)
                                }
                                Text("متابعة", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                            }
                        }
                    }
                    items(surahs, key = { it.number }) { s ->
                        LuxuryCard(onClick = {
                            if (isWarsh) {
                                scope.launch {
                                    val p = app.repository.getWarshStartPageForSurah(s.number)
                                    onOpenWarshMushaf(p)
                                }
                            } else {
                                onOpenSurah(s.number, 1)
                            }
                        }) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AyahNumberBadge(s.number)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.nameArabic, fontFamily = AmiriFontFamily, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${s.nameEnglish} • ${s.revelationType} • ${if (isWarsh) "مصحف ورش الملوّن" else "${s.ayahCount} آية"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isWarsh) {
                                    IconButton(
                                        onClick = { onOpenSurah(s.number, 1) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.FormatListBulleted, "وضع الآيات والتفسير", tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                }
                                Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        "جزء ${s.juzStart}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldDeep,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> if (isWarsh) {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            LuxuryCard(borderColor = GoldAccent, onClick = { onOpenWarshMushaf(prefs.lastWarshPage) }) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("متابعة مصحف التجويد من الصفحة ${prefs.lastWarshPage}", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = GoldAccent)
                                }
                            }
                        }
                        item {
                            // Famous shortcut for Surah Luqman (page 411) matching reference
                            LuxuryCard(borderColor = MushafGreenBorder.copy(alpha = 0.6f), onClick = { onOpenWarshMushaf(411) }) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("مثال مصحف التجويد: سورة لقمان (ص 411)", style = MaterialTheme.typography.titleSmall, color = MushafGreenBorder)
                                    Icon(Icons.Default.AutoStories, null, tint = MushafGoldTrim)
                                }
                            }
                        }
                        items((1..30).toList()) { juz ->
                            val startPage = when (juz) {
                                1 -> 1; 2 -> 22; 3 -> 42; 4 -> 62; 5 -> 82; 6 -> 102
                                7 -> 121; 8 -> 142; 9 -> 162; 10 -> 182; 11 -> 201; 12 -> 222
                                13 -> 242; 14 -> 262; 15 -> 282; 16 -> 302; 17 -> 322; 18 -> 342
                                19 -> 362; 20 -> 382; 21 -> 402; 22 -> 422; 23 -> 442; 24 -> 462
                                25 -> 482; 26 -> 502; 27 -> 522; 28 -> 542; 29 -> 562; else -> 582
                            }
                            LuxuryCard(onClick = { onOpenWarshMushaf(startPage) }) {
                                Row(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AyahNumberBadge(juz)
                                        Spacer(Modifier.width(12.dp))
                                        Text("الجزء $juz (ورش الملوّن)", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Surface(color = GoldContainer, shape = RoundedCornerShape(8.dp)) {
                                        Text("صفحة $startPage", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4A3706), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((1..30).toList()) { juz ->
                            val startSurah = surahs.lastOrNull { it.juzStart <= juz } ?: surahs.firstOrNull()
                            LuxuryCard(onClick = { startSurah?.let { onOpenSurah(it.number, 1) } }) {
                                Row(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AyahNumberBadge(juz)
                                        Spacer(Modifier.width(12.dp))
                                        Text("الجزء $juz", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        startSurah?.nameArabic ?: "",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 19.sp,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (quranBookmarks.isEmpty()) {
                        item {
                            Text(
                                "لا توجد علامات مرجعية بعد. اضغط على أي آية أو صفحة لحفظها هنا.",
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(quranBookmarks, key = { it.id }) { bm ->
                            LuxuryCard(onClick = {
                                if (bm.itemType == "warsh_page") {
                                    onOpenWarshMushaf(bm.itemKey.toIntOrNull() ?: 1)
                                } else {
                                    val parts = bm.itemKey.split(":")
                                    onOpenSurah(parts.getOrNull(0)?.toIntOrNull() ?: 1, parts.getOrNull(1)?.toIntOrNull() ?: 1)
                                }
                            }) {
                                Row(
                                    Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Bookmark, null, tint = GoldAccent)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(bm.title, style = MaterialTheme.typography.titleMedium)
                                        Text(bm.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { scope.launch { app.repository.removeBookmark(bm) } }) {
                                        Icon(Icons.Default.DeleteOutline, "حذف")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    surahNumber: Int,
    initialAyah: Int = 1,
    onBack: () -> Unit,
    onOpenWarshMushaf: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = isAppDarkTheme(prefs.themeMode)
    val audioState by app.audioPlayer.state.collectAsState()
    val downloadStates by app.downloadManager.states.collectAsState()
    val isWarsh = prefs.quranRiwayah == "warsh"

    var surah by remember { mutableStateOf<SurahEntity?>(null) }
    var hafsAyahs by remember { mutableStateOf<List<AyahEntity>>(emptyList()) }
    var warshAyahs by remember { mutableStateOf<List<WarshAyahEntity>>(emptyList()) }
    var warshStartPage by remember { mutableIntStateOf(1) }
    var continuousMode by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var selectedAyahNumber by remember { mutableIntStateOf(-1) }
    var selectedAyahText by remember { mutableStateOf("") }
    var selectedAyahBookmarked by remember { mutableStateOf(false) }

    var tafsirSource by remember { mutableStateOf(prefs.selectedTafsir) }
    var tafsirText by remember { mutableStateOf<String?>(null) }
    var loadingTafsir by remember { mutableStateOf(false) }
    var asbabList by remember { mutableStateOf<List<AsbabNuzulEntity>>(emptyList()) }

    val listState = rememberLazyListState()

    LaunchedEffect(surahNumber) {
        val s = app.repository.getSurah(surahNumber)
        val hList = app.repository.getAyahsBySurah(surahNumber)
        val wList = app.repository.getWarshAyahsBySurah(surahNumber)
        warshStartPage = app.repository.getWarshStartPageForSurah(surahNumber)
        surah = s
        hafsAyahs = hList
        warshAyahs = wList
        if (s != null) {
            app.prefs.setLastRead(s.number, initialAyah.coerceAtLeast(1))
            app.repository.recordHistory("surah", "${s.number}:$initialAyah", s.nameArabic, if (isWarsh) "رواية ورش — آية $initialAyah" else "آية $initialAyah")
        }
        val targetSize = if (isWarsh) wList.size else hList.size
        if (initialAyah > 1 && targetSize > 0) {
            listState.scrollToItem(initialAyah.coerceAtMost(targetSize))
        }
    }

    LaunchedEffect(selectedAyahNumber, tafsirSource, isWarsh) {
        if (selectedAyahNumber <= 0) return@LaunchedEffect
        val s = surah ?: return@LaunchedEffect
        loadingTafsir = true
        val lookupAyah = if (isWarsh) mapWarshAyahToHafsTafsirNumber(s.number, selectedAyahNumber) else selectedAyahNumber
        tafsirText = app.repository.getTafsirWithOnDemandFetch(tafsirSource, s.number, lookupAyah)
        asbabList = app.repository.getAsbabForAyah(s.number, lookupAyah)
        selectedAyahBookmarked = app.repository.isBookmarked("ayah", "${s.number}:$selectedAyahNumber")
        loadingTafsir = false
    }

    val activeReciterId = if (isWarsh) prefs.selectedWarshReciter else prefs.selectedReciter
    val activeReciterList = if (isWarsh) IslamicCatalog.WARSH_RECITERS else IslamicCatalog.RECITERS
    val currentReciter = activeReciterList.firstOrNull { it.id == activeReciterId } ?: activeReciterList.first()
    val dlKey = "audio_${currentReciter.id}_$surahNumber"
    val dlState = downloadStates[dlKey]
    val isAudioDownloaded = remember(surah, currentReciter.id, dlState?.isCompleted) {
        surah?.let { app.downloadManager.isSurahAudioDownloaded(currentReciter.id, it.number, it.ayahCount) } ?: false
    }
    val displayAyahCount = if (isWarsh) warshAyahs.size else hafsAyahs.size

    Scaffold(
        topBar = {
            EncyclopediaTopBar(
                title = surah?.nameArabic ?: "جارٍ التحميل...",
                subtitle = "${if (isWarsh) "ورش الملوّن" else "حفص"} • ${currentReciter.nameArabic}",
                onBack = onBack,
                actions = {
                    if (isWarsh) {
                        IconButton(onClick = { scope.launch { app.prefs.setTajweedColorsEnabled(!prefs.tajweedColorsEnabled) } }) {
                            Icon(
                                Icons.Default.Palette,
                                contentDescription = "التجويد الملون",
                                tint = if (prefs.tajweedColorsEnabled) GoldLight else Color.White.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(onClick = { onOpenWarshMushaf(warshStartPage) }) {
                            Icon(Icons.Default.AutoStories, contentDescription = "عرض بالصفحات")
                        }
                    }
                    IconButton(onClick = { continuousMode = !continuousMode }) {
                        Icon(
                            if (continuousMode) Icons.Default.ViewAgenda else Icons.AutoMirrored.Filled.Article,
                            contentDescription = "تبديل وضع القراءة"
                        )
                    }
                    IconButton(onClick = { showReciterDialog = true }) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = "تغيير القارئ")
                    }
                    IconButton(onClick = {
                        val s = surah ?: return@IconButton
                        if (isAudioDownloaded) {
                            Toast.makeText(context, "السورة محملة مسبقاً لهذا القارئ", Toast.LENGTH_SHORT).show()
                        } else {
                            app.downloadManager.downloadSurahAudio(currentReciter.id, s)
                            Toast.makeText(context, "بدأ تحميل تلاوة ${s.nameArabic}", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(
                            if (isAudioDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                            contentDescription = "تحميل السورة",
                            tint = if (isAudioDownloaded) GoldLight else Color.White
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    RiwayahSwitcher(
                        selectedRiwayah = prefs.quranRiwayah,
                        onSelect = { r -> scope.launch { app.prefs.setQuranRiwayah(r) } }
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val s = surah ?: return@IconButton
                                    if (audioState.isActive && audioState.surahNumber == s.number && audioState.isPlaying) {
                                        app.audioPlayer.togglePlayPause()
                                    } else if (isWarsh) {
                                        app.audioPlayer.playFullSurahAudio(s, currentReciter)
                                    } else {
                                        app.audioPlayer.playSurah(s, hafsAyahs, 1, currentReciter.id)
                                    }
                                },
                                modifier = Modifier.background(EmeraldPrimary, RoundedCornerShape(10.dp)).size(38.dp)
                            ) {
                                Icon(
                                    if (audioState.isActive && audioState.surahNumber == surahNumber && audioState.isPlaying)
                                        Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "تشغيل السورة",
                                    tint = Color.White
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (isWarsh) "استماع (ورش — ${currentReciter.nameArabic})" else "استماع للسورة كاملة",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    if (isAudioDownloaded) "محمّلة للعمل دون إنترنت" else "اضغط على أي آية للتفسير أو الحفظ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilterChip(
                            selected = if (isWarsh) audioState.repeatSurah else audioState.repeatAyahCount != 1,
                            onClick = { showRepeatDialog = true },
                            label = {
                                val lbl = if (isWarsh) (if (audioState.repeatSurah) "تكرار ✓" else "تكرار")
                                else "تكرار ${if (audioState.repeatAyahCount == -1) "∞" else "${audioState.repeatAyahCount}×"}"
                                Text(lbl, style = MaterialTheme.typography.labelSmall)
                            }
                        )
                    }
                    if (dlState?.isDownloading == true) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(progress = { dlState.progress }, modifier = Modifier.fillMaxWidth(), color = EmeraldPrimary)
                        Text("جارٍ تحميل التلاوة... ${(dlState.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                    }
                }
            }

            val s = surah
            if (s == null || (isWarsh && warshAyahs.isEmpty()) || (!isWarsh && hafsAyahs.isEmpty())) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            } else if (continuousMode) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)
                ) {
                    if (isWarsh) {
                        MushafGreenGoldFrame(isDark = isDark) {
                            Column {
                                TajweedSurahBanner(
                                    nameArabic = s.nameArabic,
                                    surahNumber = s.number,
                                    ayahCount = displayAyahCount,
                                    showBismillah = s.number != 9,
                                    isDark = isDark
                                )
                                Spacer(Modifier.height(10.dp))
                                val fullText = warshAyahs.joinToString(" ") { it.textWarsh }
                                val styled = remember(fullText, isDark, prefs.tajweedColorsEnabled) {
                                    WarshTajweedColorizer.colorize(fullText, isDark, prefs.tajweedColorsEnabled)
                                }
                                Text(
                                    text = styled,
                                    fontFamily = WarshFontFamily,
                                    fontSize = (24 * prefs.fontScale).sp,
                                    lineHeight = (46 * prefs.fontScale).sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (prefs.tajweedColorsEnabled) {
                            TajweedLegendFooter(pageNumber = warshStartPage, isDark = isDark, showLegend = true)
                        }
                    } else {
                        SurahHeaderBanner(s.nameArabic, s.revelationType, displayAyahCount, s.number != 1 && s.number != 9)
                        Spacer(Modifier.height(16.dp))
                        val fullText = buildString {
                            hafsAyahs.forEach { a -> append(a.textUthmani); append(" ﴿${a.ayahNumber}﴾ ") }
                        }
                        Text(
                            text = fullText,
                            fontFamily = AmiriFontFamily,
                            fontSize = (24 * prefs.fontScale).sp,
                            lineHeight = (46 * prefs.fontScale).sp,
                            textAlign = TextAlign.Justify,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        if (isWarsh) {
                            TajweedSurahBanner(
                                nameArabic = s.nameArabic,
                                surahNumber = s.number,
                                ayahCount = displayAyahCount,
                                showBismillah = s.number != 9,
                                isDark = isDark
                            )
                        } else {
                            SurahHeaderBanner(s.nameArabic, s.revelationType, displayAyahCount, s.number != 1 && s.number != 9)
                        }
                    }
                    if (isWarsh) {
                        items(warshAyahs, key = { it.id }) { a ->
                            val cleanDisplay = cleanWarshTrailingDigits(a.textWarsh)
                            val styled = remember(a.textWarsh, isDark, prefs.tajweedColorsEnabled) {
                                WarshTajweedColorizer.colorize(a.textWarsh, isDark, prefs.tajweedColorsEnabled)
                            }
                            LuxuryCard(onClick = {
                                selectedAyahNumber = a.ayahNumber
                                selectedAyahText = a.textWarsh
                            }) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AyahNumberBadge(a.ayahNumber)
                                            Spacer(Modifier.width(8.dp))
                                            Surface(color = GoldContainer, shape = RoundedCornerShape(6.dp)) {
                                                Text("ورش", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = Color(0xFF4A3706))
                                            }
                                        }
                                        ActionIconRow(
                                            onCopy = { copyText(context, "آية (ورش)", "$cleanDisplay [${s.nameArabic}: ${a.ayahNumber} — رواية ورش]") },
                                            onShare = { shareText(context, "$cleanDisplay\n[${s.nameArabic}: ${a.ayahNumber} — رواية ورش عن نافع]") }
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = styled,
                                        fontFamily = WarshFontFamily,
                                        fontSize = (24 * prefs.fontScale).sp,
                                        lineHeight = (44 * prefs.fontScale).sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "صفحة ${a.page} • جزء ${a.juz} • مصحف التجويد الملوّن",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(hafsAyahs, key = { it.id }) { a ->
                            val isCurrentlyPlaying = audioState.isActive &&
                                !audioState.isFullSurahStream &&
                                audioState.surahNumber == a.surahNumber &&
                                audioState.currentAyahNumber == a.ayahNumber
                            LuxuryCard(
                                borderColor = if (isCurrentlyPlaying) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                onClick = {
                                    selectedAyahNumber = a.ayahNumber
                                    selectedAyahText = a.textUthmani
                                }
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AyahNumberBadge(a.ayahNumber)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (a.sajda == 1) {
                                                Surface(color = GoldContainer, shape = RoundedCornerShape(6.dp)) {
                                                    Text("سجدة", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                                                }
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            IconButton(
                                                onClick = { app.audioPlayer.playSingleAyah(s, a, currentReciter.id) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "تشغيل الآية", tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                            }
                                            ActionIconRow(
                                                onCopy = { copyText(context, "آية", "${a.textUthmani} [${s.nameArabic}: ${a.ayahNumber}]") },
                                                onShare = { shareText(context, "${a.textUthmani}\n[${s.nameArabic}: ${a.ayahNumber}]") }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = a.textUthmani,
                                        fontFamily = AmiriFontFamily,
                                        fontSize = (23 * prefs.fontScale).sp,
                                        lineHeight = (42 * prefs.fontScale).sp,
                                        color = if (isCurrentlyPlaying) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "صفحة ${a.page} • جزء ${a.juz} • اضغط للتفسير وأسباب النزول",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedAyahNumber > 0) {
        val s = surah
        ModalBottomSheet(onDismissRequest = { selectedAyahNumber = -1 }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${s?.nameArabic ?: ""} — آية $selectedAyahNumber", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary)
                    Row {
                        IconButton(onClick = {
                            scope.launch {
                                app.prefs.setLastRead(surahNumber, selectedAyahNumber)
                                Toast.makeText(context, "تم حفظ موضع القراءة", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.Flag, contentDescription = "حفظ موضع القراءة", tint = EmeraldPrimary)
                        }
                        IconButton(onClick = {
                            scope.launch {
                                selectedAyahBookmarked = app.repository.toggleBookmark(
                                    "ayah",
                                    "$surahNumber:$selectedAyahNumber",
                                    "${s?.nameArabic ?: ""} — آية $selectedAyahNumber (${if (isWarsh) "ورش" else "حفص"})",
                                    selectedAyahText
                                )
                            }
                        }) {
                            Icon(
                                if (selectedAyahBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "علامة مرجعية",
                                tint = GoldAccent
                            )
                        }
                    }
                }
                val styledModal = remember(selectedAyahText, isWarsh, isDark, prefs.tajweedColorsEnabled) {
                    if (isWarsh) WarshTajweedColorizer.colorize(selectedAyahText, isDark, prefs.tajweedColorsEnabled)
                    else androidx.compose.ui.text.AnnotatedString(selectedAyahText)
                }
                Text(
                    text = styledModal,
                    fontFamily = if (isWarsh) WarshFontFamily else AmiriFontFamily,
                    fontSize = 23.sp,
                    lineHeight = 40.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IslamicCatalog.TAFSIR_SOURCES) { src ->
                        FilterChip(
                            selected = tafsirSource == src.key,
                            onClick = {
                                tafsirSource = src.key
                                scope.launch { app.prefs.setSelectedTafsir(src.key) }
                            },
                            label = { Text(src.titleArabic) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (loadingTafsir) {
                    Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                } else {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            val srcInfo = IslamicCatalog.TAFSIR_SOURCES.firstOrNull { it.key == tafsirSource }
                            Text(srcInfo?.titleArabic ?: tafsirSource, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                            Text(srcInfo?.authorArabic ?: "", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = tafsirText ?: "هذا التفسير غير محمّل بعد لهذه السورة دون إنترنت. اتصل بالإنترنت لتحميله تلقائياً أو استخدم مركز التنزيلات لتحميل الكتاب كاملاً.",
                                style = MaterialTheme.typography.bodyLarge,
                                lineHeight = 28.sp
                            )
                        }
                    }
                }
                if (asbabList.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("أسباب النزول", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                    Spacer(Modifier.height(6.dp))
                    asbabList.forEach { sabab ->
                        Surface(color = GoldContainer.copy(alpha = 0.4f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(sabab.title, style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(4.dp))
                                Text(sabab.narration, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(4.dp))
                                SourceBadge(sabab.source)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = { Text(if (isWarsh) "اختر قارئ رواية ورش عن نافع" else "اختر قارئ رواية حفص عن عاصم") },
            text = {
                Column {
                    activeReciterList.forEach { r ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    if (isWarsh) app.prefs.setWarshReciter(r.id) else app.prefs.setReciter(r.id)
                                }
                                if (isWarsh) {
                                    surah?.let { app.audioPlayer.playFullSurahAudio(it, r) }
                                } else {
                                    app.audioPlayer.setReciter(r.id)
                                }
                                showReciterDialog = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = currentReciter.id == r.id, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(r.nameArabic, style = MaterialTheme.typography.titleMedium)
                                Text(r.styleArabic, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showRepeatDialog) {
        AlertDialog(
            onDismissRequest = { showRepeatDialog = false },
            title = { Text("تكرار التلاوة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isWarsh) {
                        Text("عدد مرات تكرار الآية:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1 to "1×", 3 to "3×", 5 to "5×", 7 to "7×", -1 to "∞").forEach { (count, label) ->
                                FilterChip(
                                    selected = audioState.repeatAyahCount == count,
                                    onClick = { app.audioPlayer.setRepeatAyahCount(count) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تكرار السورة بالكامل")
                        Switch(checked = audioState.repeatSurah, onCheckedChange = { app.audioPlayer.toggleRepeatSurah() })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRepeatDialog = false }) { Text("تم") } }
        )
    }
}

/**
 * Full-screen swipeable 604-page Dar Al-Maarifah–style Color-Coded Tajweed Mushaf
 * in Riwayat Warsh an Nafi' (matching the user's reference printed Mushaf).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarshMushafPageScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    initialPage: Int = 1,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = isAppDarkTheme(prefs.themeMode)
    val audioState by app.audioPlayer.state.collectAsState()
    val surahs by app.repository.observeSurahs().collectAsState(initial = emptyList())
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }

    val pagerState = rememberPagerState(
        initialPage = (initialPage.coerceIn(1, 604) - 1),
        pageCount = { 604 }
    )
    val currentPage = pagerState.currentPage + 1

    var controlsVisible by remember { mutableStateOf(true) }
    var isBookmarked by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var showTafsirSheet by remember { mutableStateOf(false) }
    var tafsirSource by remember { mutableStateOf(prefs.selectedTafsir) }
    var currentPageFirstSurah by remember { mutableIntStateOf(1) }
    var currentPageAyahsSnapshot by remember { mutableStateOf<List<WarshAyahEntity>>(emptyList()) }

    val activeWarshReciter = IslamicCatalog.WARSH_RECITERS.firstOrNull { it.id == prefs.selectedWarshReciter }
        ?: IslamicCatalog.WARSH_RECITERS.first()

    LaunchedEffect(currentPage) {
        app.prefs.setLastWarshPage(currentPage)
        isBookmarked = app.repository.isBookmarked("warsh_page", currentPage.toString())
    }

    val outerPaper = if (isDark) MushafOuterParchmentDark else MushafOuterParchmentLight

    Box(modifier = Modifier.fillMaxSize().background(outerPaper)) {
        // Swipeable 604-page Mushaf (automatically RTL book flow under LocalLayoutDirection.Rtl)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val pageNum = pageIndex + 1
            var pageAyahs by remember(pageNum) { mutableStateOf<List<WarshAyahEntity>>(emptyList()) }
            var wordMeanings by remember(pageNum) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

            LaunchedEffect(pageNum) {
                val ayahs = app.repository.getWarshAyahsByPage(pageNum)
                pageAyahs = ayahs
                if (pageNum == currentPage) {
                    currentPageAyahsSnapshot = ayahs
                    ayahs.firstOrNull()?.let { currentPageFirstSurah = it.surahNumber }
                }
                // Extract concise word meanings for the right side margin
                val extracted = mutableListOf<Pair<String, String>>()
                for (a in ayahs.take(8)) {
                    val lookupAyah = mapWarshAyahToHafsTafsirNumber(a.surahNumber, a.ayahNumber)
                    val gharib = app.repository.getTafsirWithOnDemandFetch("asseraj-fi-bayan-gharib-alquran", a.surahNumber, lookupAyah)
                    if (!gharib.isNullOrBlank()) {
                        extracted.addAll(extractWordMeaningsFromGharib(gharib))
                    }
                    if (extracted.size >= 8) break
                }
                wordMeanings = extracted.distinctBy { it.first }.take(8)
            }

            val firstAyah = pageAyahs.firstOrNull()
            val headerSurah = firstAyah?.let { surahMap[it.surahNumber] }
            val headerSurahName = headerSurah?.nameArabic ?: "سورة"
            val headerSurahNum = headerSurah?.number ?: 1
            val juzNum = firstAyah?.juz ?: 1
            val hizbNum = approximateHizbForPage(pageNum)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { controlsVisible = !controlsVisible }
                    .verticalScroll(rememberScrollState())
                    .padding(
                        top = if (controlsVisible) 64.dp else 14.dp,
                        bottom = if (controlsVisible) 76.dp else 18.dp,
                        start = 6.dp,
                        end = 6.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Row containing Side Word-Meanings Margin (right in RTL) + Main Printed Frame
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    // Main Tajweed Mushaf Page Frame
                    Column(modifier = Modifier.weight(1f)) {
                        MushafTopTabs(
                            surahName = headerSurahName,
                            surahNumber = headerSurahNum,
                            hizbNumber = hizbNum,
                            juzNumber = juzNum,
                            isDark = isDark
                        )

                        MushafGreenGoldFrame(isDark = isDark) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (pageAyahs.isEmpty()) {
                                    Box(Modifier.fillMaxWidth().height(340.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = MushafGreenBorder)
                                    }
                                } else {
                                    val groups = remember(pageAyahs) {
                                        val res = mutableListOf<Pair<Int, MutableList<WarshAyahEntity>>>()
                                        for (a in pageAyahs) {
                                            if (res.isEmpty() || res.last().first != a.surahNumber) {
                                                res.add(a.surahNumber to mutableListOf(a))
                                            } else {
                                                res.last().second.add(a)
                                            }
                                        }
                                        res
                                    }
                                    groups.forEach { (sNum, list) ->
                                        val sInfo = surahMap[sNum]
                                        if (list.firstOrNull()?.ayahNumber == 1 && sInfo != null) {
                                            val warshCountLabel = if (sNum == 1) 7 else sInfo.ayahCount
                                            TajweedSurahBanner(
                                                nameArabic = sInfo.nameArabic,
                                                surahNumber = sInfo.number,
                                                ayahCount = warshCountLabel,
                                                showBismillah = sNum != 9,
                                                isDark = isDark
                                            )
                                            Spacer(Modifier.height(6.dp))
                                        }
                                        val pageText = remember(list) {
                                            list.joinToString(" ") { it.textWarsh }
                                        }
                                        val styledText = remember(pageText, isDark, prefs.tajweedColorsEnabled) {
                                            WarshTajweedColorizer.colorize(pageText, isDark, prefs.tajweedColorsEnabled)
                                        }
                                        val fontSz = if (prefs.showMushafMargin) (20.5f * prefs.fontScale) else (23f * prefs.fontScale)
                                        val lineHt = if (prefs.showMushafMargin) (39f * prefs.fontScale) else (44f * prefs.fontScale)
                                        Text(
                                            text = styledText,
                                            fontFamily = WarshFontFamily,
                                            fontSize = fontSz.sp,
                                            lineHeight = lineHt.sp,
                                            textAlign = TextAlign.Justify,
                                            color = if (isDark) Color(0xFFEDE6D6) else Color(0xFF1A1712),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                }
                            }
                        }

                        TajweedLegendFooter(
                            pageNumber = pageNum,
                            isDark = isDark,
                            showLegend = prefs.tajweedColorsEnabled
                        )
                    }

                    // Right-Side Word-Meanings Margin Column (matching the printed screenshot!)
                    if (prefs.showMushafMargin) {
                        MushafWordMeaningsMargin(
                            wordMeanings = wordMeanings,
                            hizbNumber = hizbNum,
                            isDark = isDark,
                            modifier = Modifier.width(74.dp).padding(top = 24.dp)
                        )
                    }
                }
            }
        }

        // Floating Top Toolbar (toggleable by tapping page)
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = MushafGreenDeep.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع", tint = Color.White)
                        }
                        Column(Modifier.clickable { showJumpDialog = true }) {
                            val sName = surahMap[currentPageFirstSurah]?.nameArabic ?: "مصحف ورش"
                            Text(sName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("صفحة $currentPage / 604 • اضغط للانتقال", style = MaterialTheme.typography.labelSmall, color = MushafGoldSoft)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Play Warsh Audio
                        IconButton(onClick = {
                            val s = surahMap[currentPageFirstSurah] ?: return@IconButton
                            if (audioState.isActive && audioState.surahNumber == s.number && audioState.isPlaying) {
                                app.audioPlayer.togglePlayPause()
                            } else {
                                app.audioPlayer.playFullSurahAudio(s, activeWarshReciter)
                            }
                        }) {
                            Icon(
                                if (audioState.isActive && audioState.surahNumber == currentPageFirstSurah && audioState.isPlaying)
                                    Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                "استماع ورش",
                                tint = MushafGoldSoft
                            )
                        }
                        // Toggle Tajweed Colors
                        IconButton(onClick = { scope.launch { app.prefs.setTajweedColorsEnabled(!prefs.tajweedColorsEnabled) } }) {
                            Icon(
                                Icons.Default.Palette,
                                "تلوين التجويد",
                                tint = if (prefs.tajweedColorsEnabled) MushafGoldSoft else Color.White.copy(alpha = 0.55f)
                            )
                        }
                        // Toggle Word-Meanings Margin
                        IconButton(onClick = { scope.launch { app.prefs.setShowMushafMargin(!prefs.showMushafMargin) } }) {
                            Icon(
                                Icons.Default.ViewSidebar,
                                "هامش المعاني",
                                tint = if (prefs.showMushafMargin) MushafGoldSoft else Color.White.copy(alpha = 0.55f)
                            )
                        }
                        // Bookmark Page
                        IconButton(onClick = {
                            scope.launch {
                                val sName = surahMap[currentPageFirstSurah]?.nameArabic ?: ""
                                isBookmarked = app.repository.toggleBookmark(
                                    "warsh_page",
                                    currentPage.toString(),
                                    "مصحف التجويد (ورش) — صفحة $currentPage",
                                    sName
                                )
                                Toast.makeText(context, if (isBookmarked) "تم حفظ الصفحة $currentPage" else "تمت إزالة العلامة", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(
                                if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                "حفظ",
                                tint = if (isBookmarked) MushafGoldSoft else Color.White
                            )
                        }
                    }
                }
            }
        }

        // Floating Bottom Controls Bar
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { scope.launch { if (pagerState.currentPage < 603) pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                        enabled = pagerState.currentPage < 603
                    ) {
                        Text("التالية")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(onClick = { showTafsirSheet = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Default.MenuBook, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تفسير الصفحة", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(onClick = { showReciterDialog = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                            Icon(Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("القارئ", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    TextButton(
                        onClick = { scope.launch { if (pagerState.currentPage > 0) pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        enabled = pagerState.currentPage > 0
                    ) {
                        Text("السابقة")
                    }
                }
            }
        }
    }

    // Tafsir & Word Meanings Bottom Sheet for the current page
    if (showTafsirSheet) {
        ModalBottomSheet(onDismissRequest = { showTafsirSheet = false }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("تفسير ومعاني صفحة $currentPage", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IslamicCatalog.TAFSIR_SOURCES) { src ->
                        FilterChip(
                            selected = tafsirSource == src.key,
                            onClick = {
                                tafsirSource = src.key
                                scope.launch { app.prefs.setSelectedTafsir(src.key) }
                            },
                            label = { Text(src.titleArabic) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(currentPageAyahsSnapshot, key = { it.id }) { a ->
                        var tafsirTxt by remember(a.id, tafsirSource) { mutableStateOf<String?>(null) }
                        LaunchedEffect(a.id, tafsirSource) {
                            val lookup = mapWarshAyahToHafsTafsirNumber(a.surahNumber, a.ayahNumber)
                            tafsirTxt = app.repository.getTafsirWithOnDemandFetch(tafsirSource, a.surahNumber, lookup)
                        }
                        val styledA = remember(a.textWarsh, isDark, prefs.tajweedColorsEnabled) {
                            WarshTajweedColorizer.colorize(a.textWarsh, isDark, prefs.tajweedColorsEnabled)
                        }
                        LuxuryCard {
                            Column(Modifier.padding(12.dp)) {
                                Text("${surahMap[a.surahNumber]?.nameArabic ?: ""} — آية ${a.ayahNumber}", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                Text(styledA, fontFamily = WarshFontFamily, fontSize = 19.sp, lineHeight = 34.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(tafsirTxt ?: "جارٍ التحميل...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    // Jump to Page OR Surah dialog
    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf(currentPage.toString()) }
        var tab by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("الانتقال السريع") },
            text = {
                Column(Modifier.heightIn(max = 360.dp)) {
                    TabRow(selectedTabIndex = tab) {
                        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("برقم الصفحة") })
                        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("بالسورة") })
                    }
                    Spacer(Modifier.height(10.dp))
                    if (tab == 0) {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            label = { Text("رقم الصفحة (1 – 604)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val target = pageInput.toIntOrNull()
                                if (target != null && target in 1..604) {
                                    scope.launch { pagerState.scrollToPage(target - 1) }
                                    showJumpDialog = false
                                } else {
                                    Toast.makeText(context, "أدخل رقماً بين 1 و 604", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("انتقال إلى الصفحة") }
                    } else {
                        LazyColumn {
                            items(surahs, key = { it.number }) { s ->
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        scope.launch {
                                            val p = app.repository.getWarshStartPageForSurah(s.number)
                                            pagerState.scrollToPage((p - 1).coerceIn(0, 603))
                                            showJumpDialog = false
                                        }
                                    }.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${s.number}. ${s.nameArabic}", fontFamily = AmiriFontFamily, fontSize = 18.sp)
                                    Text("${s.ayahCount} آية", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showJumpDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = { Text("اختر قارئ رواية ورش عن نافع") },
            text = {
                Column {
                    IslamicCatalog.WARSH_RECITERS.forEach { r ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                scope.launch { app.prefs.setWarshReciter(r.id) }
                                surahMap[currentPageFirstSurah]?.let { app.audioPlayer.playFullSurahAudio(it, r) }
                                showReciterDialog = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = activeWarshReciter.id == r.id, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(r.nameArabic, style = MaterialTheme.typography.titleMedium)
                                Text(r.styleArabic, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") } }
        )
    }
}
