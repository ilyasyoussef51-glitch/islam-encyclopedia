package com.islamencyclopedia.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.AsbabNuzulEntity
import com.islamencyclopedia.app.data.db.AyahEntity
import com.islamencyclopedia.app.data.db.SurahEntity
import com.islamencyclopedia.app.data.download.IslamicCatalog
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.domain.LocalAppStrings
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun QuranHomeScreen(
    app: IslamEncyclopediaApp,
    prefs: UserPrefs,
    onOpenSurah: (Int, Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val surahs by app.repository.observeSurahs().collectAsState(initial = emptyList())
    val bookmarks by app.repository.observeBookmarks().collectAsState(initial = emptyList())
    val quranBookmarks = bookmarks.filter { it.itemType == "ayah" }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var ayahResults by remember { mutableStateOf<List<AyahEntity>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length >= 2) {
            isSearching = true
            ayahResults = app.repository.searchAyahs(searchQuery.trim())
            isSearching = false
        } else {
            ayahResults = emptyList()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(
            title = strings.secQuran,
            subtitle = "المصحف الكامل بالرسم العثماني • 114 سورة"
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث عن سورة أو آية...") },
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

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
                    item {
                        Text("نتائج البحث في الآيات (${ayahResults.size})", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                    }
                    items(ayahResults, key = { it.id }) { a ->
                        val sName = surahMap[a.surahNumber]?.nameArabic ?: "سورة ${a.surahNumber}"
                        LuxuryCard(onClick = { onOpenSurah(a.surahNumber, a.ayahNumber) }) {
                            Column(Modifier.padding(14.dp)) {
                                Text("$sName — آية ${a.ayahNumber}", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                                Spacer(Modifier.height(4.dp))
                                Text(a.textUthmani, fontFamily = AmiriFontFamily, fontSize = 20.sp, lineHeight = 34.sp)
                            }
                        }
                    }
                    if (ayahResults.isEmpty()) {
                        item {
                            Text("لم يتم العثور على آيات مطابقة.", modifier = Modifier.padding(24.dp))
                        }
                    }
                }
            }
        } else {
            TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("السور") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("الأجزاء") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("العلامات (${quranBookmarks.size})") })
            }

            when (selectedTab) {
                0 -> LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                                        "${s.nameEnglish} • ${s.revelationType} • ${s.ayahCount} آية",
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

                1 -> LazyColumn(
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

                2 -> LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (quranBookmarks.isEmpty()) {
                        item {
                            Text(
                                "لا توجد علامات مرجعية بعد. اضغط على أي آية أثناء القراءة لحفظها هنا.",
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(quranBookmarks, key = { it.id }) { bm ->
                            val parts = bm.itemKey.split(":")
                            val sNum = parts.getOrNull(0)?.toIntOrNull() ?: 1
                            val aNum = parts.getOrNull(1)?.toIntOrNull() ?: 1
                            LuxuryCard(onClick = { onOpenSurah(sNum, aNum) }) {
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
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                            app.repository.removeBookmark(bm)
                                        }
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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioState by app.audioPlayer.state.collectAsState()
    val downloadStates by app.downloadManager.states.collectAsState()

    var surah by remember { mutableStateOf<SurahEntity?>(null) }
    var ayahs by remember { mutableStateOf<List<AyahEntity>>(emptyList()) }
    var continuousMode by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var selectedAyah by remember { mutableStateOf<AyahEntity?>(null) }
    var selectedAyahBookmarked by remember { mutableStateOf(false) }

    var tafsirSource by remember { mutableStateOf(prefs.selectedTafsir) }
    var tafsirText by remember { mutableStateOf<String?>(null) }
    var loadingTafsir by remember { mutableStateOf(false) }
    var asbabList by remember { mutableStateOf<List<AsbabNuzulEntity>>(emptyList()) }

    val listState = rememberLazyListState()

    LaunchedEffect(surahNumber) {
        val s = app.repository.getSurah(surahNumber)
        val aList = app.repository.getAyahsBySurah(surahNumber)
        surah = s
        ayahs = aList
        if (s != null) {
            app.prefs.setLastRead(s.number, initialAyah.coerceIn(1, s.ayahCount))
            app.repository.recordHistory("surah", "${s.number}:$initialAyah", s.nameArabic, "آية $initialAyah")
        }
        if (initialAyah > 1 && aList.isNotEmpty()) {
            listState.scrollToItem((initialAyah).coerceAtMost(aList.size))
        }
    }

    LaunchedEffect(selectedAyah, tafsirSource) {
        val a = selectedAyah ?: return@LaunchedEffect
        loadingTafsir = true
        tafsirText = app.repository.getTafsirWithOnDemandFetch(tafsirSource, a.surahNumber, a.ayahNumber)
        asbabList = app.repository.getAsbabForAyah(a.surahNumber, a.ayahNumber)
        selectedAyahBookmarked = app.repository.isBookmarked("ayah", "${a.surahNumber}:${a.ayahNumber}")
        loadingTafsir = false
    }

    val dlKey = "audio_${prefs.selectedReciter}_$surahNumber"
    val dlState = downloadStates[dlKey]
    val isAudioDownloaded = remember(surah, prefs.selectedReciter, dlState?.isCompleted) {
        surah?.let { app.downloadManager.isSurahAudioDownloaded(prefs.selectedReciter, it.number, it.ayahCount) } ?: false
    }
    val currentReciterName = IslamicCatalog.RECITERS.firstOrNull { it.id == prefs.selectedReciter }?.nameArabic ?: "العفاسي"

    Scaffold(
        topBar = {
            EncyclopediaTopBar(
                title = surah?.nameArabic ?: "جارٍ التحميل...",
                subtitle = "$currentReciterName • ${if (isAudioDownloaded) "محمّل دون إنترنت" else "متاح للبث/التحميل"}",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { continuousMode = !continuousMode }) {
                        Icon(
                            if (continuousMode) Icons.Default.ViewAgenda else Icons.Default.Article,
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
                            app.downloadManager.downloadSurahAudio(prefs.selectedReciter, s)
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
            // Audio control strip
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
                                    } else {
                                        app.audioPlayer.playSurah(s, ayahs, 1, prefs.selectedReciter)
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
                                Text("استماع للسورة كاملة", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = if (audioState.isActive && audioState.surahNumber == surahNumber)
                                        "آية ${audioState.currentAyahNumber}" else "اضغط على أي آية للتفسير أو التلاوة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row {
                            FilterChip(
                                selected = audioState.repeatAyahCount != 1,
                                onClick = { showRepeatDialog = true },
                                label = {
                                    val lbl = if (audioState.repeatAyahCount == -1) "∞" else "${audioState.repeatAyahCount}×"
                                    Text("تكرار $lbl", style = MaterialTheme.typography.labelSmall)
                                }
                            )
                        }
                    }
                    if (dlState?.isDownloading == true) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { dlState.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = EmeraldPrimary
                        )
                        Text(
                            "جارٍ تحميل التلاوة... ${(dlState.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            // Surah Content
            val s = surah
            if (s == null || ayahs.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            } else if (continuousMode) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    SurahHeaderBanner(s.nameArabic, s.revelationType, s.ayahCount, s.number != 1 && s.number != 9)
                    Spacer(Modifier.height(16.dp))
                    val continuousText = buildString {
                        ayahs.forEach { a ->
                            append(a.textUthmani)
                            append(" ﴿${a.ayahNumber}﴾ ")
                        }
                    }
                    Text(
                        text = continuousText,
                        fontFamily = AmiriFontFamily,
                        fontSize = (24 * prefs.fontScale).sp,
                        lineHeight = (46 * prefs.fontScale).sp,
                        textAlign = TextAlign.Justify,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        SurahHeaderBanner(s.nameArabic, s.revelationType, s.ayahCount, s.number != 1 && s.number != 9)
                    }
                    items(ayahs, key = { it.id }) { a ->
                        val isCurrentlyPlaying = audioState.isActive &&
                            audioState.surahNumber == a.surahNumber &&
                            audioState.currentAyahNumber == a.ayahNumber
                        LuxuryCard(
                            borderColor = if (isCurrentlyPlaying) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            onClick = { selectedAyah = a }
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
                                            onClick = { app.audioPlayer.playSingleAyah(s, a, prefs.selectedReciter) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.VolumeUp, contentDescription = "تشغيل الآية", tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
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

    // Ayah Tafsir & Details Modal Bottom Sheet
    selectedAyah?.let { a ->
        val s = surah
        ModalBottomSheet(onDismissRequest = { selectedAyah = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${s?.nameArabic ?: ""} — آية ${a.ayahNumber}", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary)
                    Row {
                        IconButton(onClick = {
                            scope.launch {
                                app.prefs.setLastRead(a.surahNumber, a.ayahNumber)
                                Toast.makeText(context, "تم حفظ موضع القراءة", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.Flag, contentDescription = "حفظ موضع القراءة", tint = EmeraldPrimary)
                        }
                        IconButton(onClick = {
                            scope.launch {
                                selectedAyahBookmarked = app.repository.toggleBookmark(
                                    "ayah",
                                    "${a.surahNumber}:${a.ayahNumber}",
                                    "${s?.nameArabic ?: ""} — آية ${a.ayahNumber}",
                                    a.textUthmani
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
                    text = a.textUthmani,
                    fontFamily = AmiriFontFamily,
                    fontSize = 22.sp,
                    lineHeight = 38.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))

                // Tafsir Sources Selector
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
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            val srcInfo = IslamicCatalog.TAFSIR_SOURCES.firstOrNull { it.key == tafsirSource }
                            Text(
                                srcInfo?.titleArabic ?: tafsirSource,
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldPrimary
                            )
                            Text(
                                srcInfo?.authorArabic ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent
                            )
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
                        Surface(
                            color = GoldContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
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
            title = { Text("اختر القارئ") },
            text = {
                Column {
                    IslamicCatalog.RECITERS.forEach { r ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { app.prefs.setReciter(r.id) }
                                    app.audioPlayer.setReciter(r.id)
                                    showReciterDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = prefs.selectedReciter == r.id, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(r.nameArabic, style = MaterialTheme.typography.titleMedium)
                                Text(r.styleArabic, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") }
            }
        )
    }

    if (showRepeatDialog) {
        AlertDialog(
            onDismissRequest = { showRepeatDialog = false },
            title = { Text("تكرار الآية والسورة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تكرار السورة بالكامل")
                        Switch(checked = audioState.repeatSurah, onCheckedChange = { app.audioPlayer.toggleRepeatSurah() })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRepeatDialog = false }) { Text("تم") } }
        )
    }
}
