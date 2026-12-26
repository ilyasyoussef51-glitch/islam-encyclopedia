package com.islamencyclopedia.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch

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
                            Icon(
                                Icons.Default.Verified,
                                contentDescription = null,
                                tint = GoldLight,
                                modifier = Modifier.size(16.dp)
                            )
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
    // In Warsh, Bismillah is not numbered as Ayah 1 of Al-Fatihah, while in Hafs it is Ayah 1
    return if (surahNumber == 1) (warshAyahNumber + 1).coerceAtMost(7) else warshAyahNumber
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
            subtitle = if (isWarsh) "برواية ورش عن نافع — مصحف المدينة (604 صفحة / 6,214 آية)"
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
                            LuxuryCard(onClick = { onOpenSurah(a.surahNumber, a.ayahNumber) }) {
                                Column(Modifier.padding(14.dp)) {
                                    Text("$sName — آية ${a.ayahNumber} • صفحة ${a.page}", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                    Spacer(Modifier.height(4.dp))
                                    Text(a.textWarsh, fontFamily = WarshFontFamily, fontSize = 21.sp, lineHeight = 36.sp)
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
                                color = EmeraldPrimary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.AutoStories, null, tint = GoldLight, modifier = Modifier.size(32.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text("فتح مصحف ورش بالصفحات (604 صفحة)", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                                Text("خط مجمع الملك فهد الرسمي لورش • آخر صفحة: ${prefs.lastWarshPage}", style = MaterialTheme.typography.bodySmall, color = GoldLight)
                                            }
                                        }
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = GoldLight)
                                    }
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
                        LuxuryCard(onClick = { onOpenSurah(s.number, 1) }) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AyahNumberBadge(s.number)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(s.nameArabic, fontFamily = AmiriFontFamily, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${s.nameEnglish} • ${s.revelationType} • ${if (isWarsh) "رواية ورش" else "${s.ayahCount} آية"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                    Text("متابعة المصحف من الصفحة ${prefs.lastWarshPage}", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = GoldAccent)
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
                                        Text("الجزء $juz (ورش)", style = MaterialTheme.typography.titleMedium)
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
                                    IconButton(onClick = {
                                        scope.launch { app.repository.removeBookmark(bm) }
                                    }) {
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
                subtitle = "${if (isWarsh) "ورش" else "حفص"} • ${currentReciter.nameArabic}",
                onBack = onBack,
                actions = {
                    if (isWarsh) {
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
                                    if (isWarsh) "استماع للسورة (ورش — ${currentReciter.nameArabic})" else "استماع للسورة كاملة",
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
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
                ) {
                    SurahHeaderBanner(
                        s.nameArabic,
                        s.revelationType,
                        displayAyahCount,
                        if (isWarsh) s.number != 9 else (s.number != 1 && s.number != 9)
                    )
                    Spacer(Modifier.height(16.dp))
                    if (isWarsh) {
                        val fullText = warshAyahs.joinToString(" ") { it.textWarsh }
                        Text(
                            text = fullText,
                            fontFamily = WarshFontFamily,
                            fontSize = (25 * prefs.fontScale).sp,
                            lineHeight = (48 * prefs.fontScale).sp,
                            textAlign = TextAlign.Justify,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    } else {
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
                        SurahHeaderBanner(
                            s.nameArabic,
                            s.revelationType,
                            displayAyahCount,
                            if (isWarsh) s.number != 9 else (s.number != 1 && s.number != 9)
                        )
                    }
                    if (isWarsh) {
                        items(warshAyahs, key = { it.id }) { a ->
                            val cleanDisplay = cleanWarshTrailingDigits(a.textWarsh)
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
                                        text = a.textWarsh,
                                        fontFamily = WarshFontFamily,
                                        fontSize = (24 * prefs.fontScale).sp,
                                        lineHeight = (44 * prefs.fontScale).sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "صفحة ${a.page} • جزء ${a.juz} • مصحف ورش (مجمع الملك فهد)",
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
                Text(
                    text = selectedAyahText,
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

/** Authentic 604-page Mushaf Warsh an Nafi' viewer (KFGQPC Warsh v10) */
@Composable
fun WarshMushafPageScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    initialPage: Int = 1,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val surahs by app.repository.observeSurahs().collectAsState(initial = emptyList())
    val surahMap = remember(surahs) { surahs.associateBy { it.number } }

    var currentPage by remember { mutableIntStateOf(initialPage.coerceIn(1, 604)) }
    var pageAyahs by remember { mutableStateOf<List<WarshAyahEntity>>(emptyList()) }
    var isBookmarked by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentPage) {
        pageAyahs = app.repository.getWarshAyahsByPage(currentPage)
        app.prefs.setLastWarshPage(currentPage)
        isBookmarked = app.repository.isBookmarked("warsh_page", currentPage.toString())
    }

    val firstAyah = pageAyahs.firstOrNull()
    val headerSurahName = firstAyah?.let { surahMap[it.surahNumber]?.nameArabic } ?: "مصحف ورش"
    val currentJuz = firstAyah?.juz ?: 1

    Scaffold(
        topBar = {
            EncyclopediaTopBar(
                title = "مصحف ورش عن نافع",
                subtitle = "$headerSurahName • الجزء $currentJuz • صفحة $currentPage / 604",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showJumpDialog = true }) {
                        Icon(Icons.Default.Pin, contentDescription = "الانتقال إلى صفحة")
                    }
                    IconButton(onClick = {
                        scope.launch {
                            isBookmarked = app.repository.toggleBookmark(
                                "warsh_page",
                                currentPage.toString(),
                                "مصحف ورش — صفحة $currentPage",
                                "$headerSurahName • الجزء $currentJuz"
                            )
                            Toast.makeText(
                                context,
                                if (isBookmarked) "تم حفظ الصفحة $currentPage" else "تمت إزالة العلامة",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }) {
                        Icon(
                            if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "حفظ الصفحة",
                            tint = if (isBookmarked) GoldLight else Color.White
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = { if (currentPage < 604) currentPage++ },
                        enabled = currentPage < 604
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("الصفحة التالية")
                    }
                    Surface(
                        onClick = { showJumpDialog = true },
                        color = GoldContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "$currentPage / 604",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4A3706)
                        )
                    }
                    OutlinedButton(
                        onClick = { if (currentPage > 1) currentPage-- },
                        enabled = currentPage > 1
                    ) {
                        Text("السابقة")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Parchment Mushaf Frame with double gold/emerald border
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.dp, GoldAccent, RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 18.dp)
                ) {
                    if (pageAyahs.isEmpty()) {
                        Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                        }
                    } else {
                        // Group contiguous ayahs by surah so each new surah gets its ornate banner
                        val groups = remember(pageAyahs) {
                            val res = mutableListOf<Pair<Int, List<WarshAyahEntity>>>()
                            for (a in pageAyahs) {
                                if (res.isEmpty() || res.last().first != a.surahNumber) {
                                    res.add(a.surahNumber to mutableListOf(a))
                                } else {
                                    (res.last().second as MutableList<WarshAyahEntity>).add(a)
                                }
                            }
                            res
                        }
                        groups.forEach { (sNum, list) ->
                            val sInfo = surahMap[sNum]
                            if (list.firstOrNull()?.ayahNumber == 1 && sInfo != null) {
                                SurahHeaderBanner(
                                    nameArabic = sInfo.nameArabic,
                                    revelationType = sInfo.revelationType,
                                    ayahCount = list.size.takeIf { sNum == 1 } ?: sInfo.ayahCount,
                                    showBismillah = sNum != 9
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                            val text = list.joinToString(" ") { it.textWarsh }
                            Text(
                                text = text,
                                fontFamily = WarshFontFamily,
                                fontSize = (24 * prefs.fontScale).sp,
                                lineHeight = (46 * prefs.fontScale).sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = GoldAccent.copy(alpha = 0.45f))
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("رواية ورش عن نافع من طريق الأزرق", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        Text("صفحة $currentPage", style = MaterialTheme.typography.labelSmall, color = GoldAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "النص والخط: مصحف المدينة النبوية برواية ورش عن نافع (مجمع الملك فهد — الإصدار 10)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf(currentPage.toString()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("الانتقال إلى صفحة (1 – 604)") },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it.filter(Char::isDigit).take(3) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    label = { Text("رقم الصفحة") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = pageInput.toIntOrNull()
                    if (target != null && target in 1..604) {
                        currentPage = target
                        showJumpDialog = false
                    } else {
                        Toast.makeText(context, "أدخل رقماً بين 1 و 604", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("انتقال") }
            },
            dismissButton = { TextButton(onClick = { showJumpDialog = false }) { Text("إلغاء") } }
        )
    }
}
