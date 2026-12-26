package com.islamencyclopedia.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.ArticleEntity
import com.islamencyclopedia.app.data.db.QaItemEntity
import com.islamencyclopedia.app.data.db.QuizQuestionEntity
import com.islamencyclopedia.app.data.download.IslamicCatalog
import com.islamencyclopedia.app.data.notifications.ReminderScheduler
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.data.repository.EncyclopediaStats
import com.islamencyclopedia.app.data.repository.GlobalSearchResult
import com.islamencyclopedia.app.domain.LocalAppStrings
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreHubScreen(prefs: UserPrefs, onNavigate: (String) -> Unit) {
    val strings = LocalAppStrings.current
    val items = listOf(
        Triple(strings.favorites + " و " + strings.history, "المحتوى المحفوظ وسجل آخر قراءة", "favorites") to Icons.Default.Bookmark,
        Triple(strings.downloads, "تنزيل التلاوات وكتب التفسير ودواوين الحديث", "downloads") to Icons.Default.CloudDownload,
        Triple(strings.contentAdmin, "إحصائيات الموسوعة، إضافة/تعديل المحتوى، وتصدير النسخة الاحتياطية", "admin") to Icons.Default.AdminPanelSettings,
        Triple(strings.settings, "الوضع الليلي، حجم الخط، اللغة (AR/FR/EN)، الحساب والمزامنة", "settings") to Icons.Default.Settings
    )
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(
            title = strings.navMore,
            subtitle = if (prefs.userName.isNotBlank()) "مرحباً ${prefs.userName}" else strings.appTitle
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items) { (info, icon) ->
                LuxuryCard(onClick = { onNavigate(info.third) }) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = EmeraldPrimary, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(info.first, style = MaterialTheme.typography.titleMedium)
                            Text(info.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = GoldAccent)
                    }
                }
            }
            item {
                LuxuryCard(borderColor = GoldAccent.copy(alpha = 0.6f)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("عن موسوعة الإسلام الشاملة", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "الإصدار 1.0.0 — مصممة بمحتوى إسلامي موثق (القرآن الكريم بالرسم العثماني، التفاسير المعتمدة، الصحيحان والسنن والموطأ، العقيدة، الفقه المقارن، السيرة، قصص الأنبياء، التاريخ الإسلامي، الأذكار، المواقيت والقبلة، والاختبارات).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSearchScreen(
    app: IslamEncyclopediaApp,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("all") }
    var results by remember { mutableStateOf<List<GlobalSearchResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        if (query.trim().length >= 2) {
            loading = true
            results = app.repository.globalSearch(query.trim())
            loading = false
        } else {
            results = emptyList()
        }
    }

    val types = listOf("all" to "الكل", "quran" to "القرآن", "hadith" to "الحديث", "article" to "المقالات", "prophet" to "الأنبياء", "dhikr" to "الأذكار", "qa" to "الأسئلة")
    val filtered = results.filter { filterType == "all" || it.type == filterType }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "البحث الشامل", subtitle = "ابحث في جميع أقسام الموسوعة", onBack = onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("اكتب كلمة البحث (بدون تشكيل أو بالتشكيل)...") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = EmeraldPrimary) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "مسح") }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(types) { (k, lbl) ->
                FilterChip(selected = filterType == k, onClick = { filterType = k }, label = { Text(lbl) })
            }
        }
        Spacer(Modifier.height(6.dp))
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = EmeraldPrimary) }
        } else {
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    if (query.trim().length >= 2) {
                        Text("النتائج: ${filtered.size}", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                    } else {
                        Text("أدخل حرفين على الأقل للبحث في القرآن والأحاديث والعقيدة والفقه والسيرة والأذكار والفتاوى الموثقة.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(filtered, key = { it.id }) { res ->
                    LuxuryCard(onClick = { onNavigate(res.routeTarget) }) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Surface(color = EmeraldContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(res.typeLabelArabic, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(res.title, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                            Text(res.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesHistoryScreen(
    app: IslamEncyclopediaApp,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val bookmarks by app.repository.observeBookmarks().collectAsState(initial = emptyList())
    val history by app.repository.observeHistory().collectAsState(initial = emptyList())
    var tab by remember { mutableIntStateOf(0) }
    val fmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(
            title = "المفضلة وسجل القراءة",
            onBack = onBack,
            actions = {
                if (tab == 1 && history.isNotEmpty()) {
                    IconButton(onClick = { scope.launch { app.repository.clearHistory() } }) {
                        Icon(Icons.Default.DeleteSweep, "مسح السجل")
                    }
                }
            }
        )
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("المفضلة (${bookmarks.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("آخر قراءة (${history.size})") })
        }

        if (tab == 0) {
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bookmarks.isEmpty()) item { Text("مكتبة المفضلة فارغة حالياً.", modifier = Modifier.padding(24.dp)) }
                items(bookmarks, key = { it.id }) { bm ->
                    LuxuryCard(onClick = {
                        when (bm.itemType) {
                            "ayah" -> {
                                val p = bm.itemKey.split(":")
                                onNavigate("surah/${p.getOrNull(0) ?: 1}/${p.getOrNull(1) ?: 1}")
                            }
                            "hadith" -> onNavigate("hadith/ara-nawawi")
                            "prophet" -> onNavigate("prophets")
                            "qa" -> onNavigate("qa")
                            else -> onNavigate(bm.itemKey.substringBefore("_"))
                        }
                    }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bookmark, null, tint = GoldAccent)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(bm.title, style = MaterialTheme.typography.titleMedium)
                                Text(bm.subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { scope.launch { app.repository.removeBookmark(bm) } }) {
                                Icon(Icons.Default.DeleteOutline, "إزالة")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (history.isEmpty()) item { Text("لا يوجد سجل قراءة بعد.", modifier = Modifier.padding(24.dp)) }
                items(history, key = { it.id }) { h ->
                    LuxuryCard(onClick = {
                        when (h.itemType) {
                            "surah" -> {
                                val p = h.itemKey.split(":")
                                onNavigate("surah/${p.getOrNull(0) ?: 1}/${p.getOrNull(1) ?: 1}")
                            }
                            "prophet" -> onNavigate("prophets")
                            else -> onNavigate(h.itemKey.substringBefore("_"))
                        }
                    }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.History, null, tint = EmeraldPrimary)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.title, style = MaterialTheme.typography.titleMedium)
                                Text("${h.subtitle} • ${fmt.format(Date(h.visitedAt))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadManagerScreen(app: IslamEncyclopediaApp, prefs: UserPrefs, onBack: () -> Unit) {
    val context = LocalContext.current
    val dlStates by app.downloadManager.states.collectAsState()
    val collections by app.repository.observeHadithCollections().collectAsState(initial = emptyList())
    val surahs by app.repository.observeSurahs().collectAsState(initial = emptyList())
    val audioBytes = remember(dlStates) { app.downloadManager.totalAudioSizeBytes() }
    val audioMb = audioBytes / (1024f * 1024f)

    var tab by remember { mutableIntStateOf(0) }
    var tafsirCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    LaunchedEffect(dlStates, tab) {
        val m = mutableMapOf<String, Int>()
        IslamicCatalog.TAFSIR_SOURCES.forEach { src ->
            m[src.key] = app.repository.countCachedSurahsForTafsir(src.key)
        }
        tafsirCounts = m
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(
            title = "مركز التنزيلات دون إنترنت",
            subtitle = "التلاوات المحمّلة: %.1f MB".format(audioMb),
            onBack = onBack
        )
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("التفاسير") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("كتب الحديث") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("تلاوات السور") })
        }

        when (tab) {
            0 -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(IslamicCatalog.TAFSIR_SOURCES) { src ->
                    val cachedSurahs = tafsirCounts[src.key] ?: 0
                    val key = "tafsir_${src.key}"
                    val st = dlStates[key]
                    LuxuryCard {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(src.titleArabic, style = MaterialTheme.typography.titleMedium)
                                    Text("${src.authorArabic} • محمّل: $cachedSurahs / 114 سورة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (cachedSurahs >= 114 || !src.canDownloadFull) {
                                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                        Text("مكتمل", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = EmeraldDeep)
                                    }
                                } else {
                                    Row {
                                        if (cachedSurahs > 0) {
                                            IconButton(onClick = { app.downloadManager.deleteTafsirBook(src.key) }) {
                                                Icon(Icons.Default.DeleteOutline, "حذف")
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                app.downloadManager.downloadFullTafsir(src.key, src.titleArabic)
                                                Toast.makeText(context, "بدأ تحميل ${src.titleArabic}", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                        ) { Text(if (st?.isDownloading == true) "جارٍ..." else "تحميل") }
                                    }
                                }
                            }
                            if (st?.isDownloading == true) {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth(), color = EmeraldPrimary)
                            }
                            st?.errorMessage?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(collections, key = { it.slug }) { col ->
                    val key = "hadith_${col.slug}"
                    val st = dlStates[key]
                    LuxuryCard {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(col.titleArabic, style = MaterialTheme.typography.titleMedium)
                                    Text(col.authorArabic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (col.isFullyDownloaded == 1) {
                                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                        Text("محمّل كاملاً", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = EmeraldDeep)
                                    }
                                } else {
                                    Button(
                                        onClick = { app.downloadManager.downloadFullHadithCollection(col) },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                    ) { Text(if (st?.isDownloading == true) "جارٍ..." else "تحميل الكل") }
                                }
                            }
                            if (st?.isDownloading == true) {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth(), color = EmeraldPrimary)
                            }
                            st?.errorMessage?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            2 -> {
                var audioRiwayah by remember { mutableStateOf(prefs.quranRiwayah) }
                val activeReciterId = if (audioRiwayah == "warsh") prefs.selectedWarshReciter else prefs.selectedReciter
                val activeReciterList = if (audioRiwayah == "warsh") IslamicCatalog.WARSH_RECITERS else IslamicCatalog.RECITERS
                val activeReciter = activeReciterList.firstOrNull { it.id == activeReciterId } ?: activeReciterList.first()
                LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = audioRiwayah == "warsh",
                                onClick = { audioRiwayah = "warsh" },
                                label = { Text("قراء ورش عن نافع") }
                            )
                            FilterChip(
                                selected = audioRiwayah == "hafs",
                                onClick = { audioRiwayah = "hafs" },
                                label = { Text("قراء حفص عن عاصم") }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("القارئ الحالي: ${activeReciter.nameArabic} (${activeReciter.styleArabic})", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                    }
                    items(surahs, key = { it.number }) { s ->
                        val key = "audio_${activeReciter.id}_${s.number}"
                        val st = dlStates[key]
                        val downloaded = remember(s.number, activeReciter.id, st?.isCompleted) {
                            app.downloadManager.isSurahAudioDownloaded(activeReciter.id, s.number, s.ayahCount)
                        }
                        LuxuryCard {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${s.number}. ${s.nameArabic}", style = MaterialTheme.typography.titleMedium)
                                    if (downloaded) {
                                        IconButton(onClick = { app.downloadManager.deleteSurahAudio(activeReciter.id, s.number) }) {
                                            Icon(Icons.Default.DeleteOutline, "حذف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    } else {
                                        IconButton(onClick = { app.downloadManager.downloadSurahAudio(activeReciter.id, s) }) {
                                            Icon(Icons.Default.Download, "تحميل", tint = EmeraldPrimary)
                                        }
                                    }
                                }
                                if (st?.isDownloading == true) {
                                    LinearProgressIndicator(progress = { st.progress }, modifier = Modifier.fillMaxWidth(), color = EmeraldPrimary)
                                }
                                st?.errorMessage?.let { err ->
                                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContentAdminScreen(app: IslamEncyclopediaApp, prefs: UserPrefs, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stats by remember { mutableStateOf(EncyclopediaStats()) }
    val userArticles by app.repository.observeUserArticles().collectAsState(initial = emptyList())
    val userQa by app.repository.observeUserQaItems().collectAsState(initial = emptyList())
    val userQuiz by app.repository.observeUserQuizQuestions().collectAsState(initial = emptyList())

    var activeDialog by remember { mutableStateOf<String?>(null) } // article, qa, quiz

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = app.repository.exportBackupJson(prefs.userName, prefs.userEmail)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                app.prefs.setLastSyncEpoch(System.currentTimeMillis())
                Toast.makeText(context, "تم تصدير النسخة الاحتياطية بنجاح", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                    val count = app.repository.importBackupJson(raw)
                    Toast.makeText(context, "تم استيراد $count سجل بنجاح", Toast.LENGTH_SHORT).show()
                    stats = app.repository.getStats()
                }.onFailure {
                    Toast.makeText(context, "ملف غير صالح", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(userArticles.size, userQa.size, userQuiz.size) {
        stats = app.repository.getStats()
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "لوحة إدارة المحتوى (CMS)", subtitle = "إضافة وتحديث وتصدير المحتوى الموثق", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                LuxuryCard(borderColor = GoldAccent) {
                    Column(Modifier.padding(14.dp)) {
                        Text("إحصائيات قاعدة البيانات الحية", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("آيات حفص: ${stats.ayahs} • آيات ورش: ${stats.warshAyahs} • التفاسير: ${stats.tafsirs}", style = MaterialTheme.typography.bodySmall)
                        Text("الأحاديث: ${stats.hadiths} • العقيدة: ${stats.aqeedah} • الفقه: ${stats.fiqh} • المذاهب المقارنة: ${stats.fiqhComparisons}", style = MaterialTheme.typography.bodySmall)
                        Text("السيرة: ${stats.seerah} • التاريخ: ${stats.history} • قصص الأنبياء: ${stats.prophets}", style = MaterialTheme.typography.bodySmall)
                        Text("أسماء الله: ${stats.allahNames} • الدروس: ${stats.lessons} • الأذكار: ${stats.adhkar}", style = MaterialTheme.typography.bodySmall)
                        Text("الأسئلة والأجوبة: ${stats.qa} • بنك الاختبارات: ${stats.quiz}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { activeDialog = "article" }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) { Text("+ مقال") }
                    Button(onClick = { activeDialog = "qa" }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) { Text("+ سؤال") }
                    Button(onClick = { activeDialog = "quiz" }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)) { Text("+ اختبار") }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { exportLauncher.launch("islam_encyclopedia_backup.json") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.FileUpload, null); Spacer(Modifier.width(4.dp)); Text("تصدير JSON")
                    }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(4.dp)); Text("استيراد JSON")
                    }
                }
            }
            item { Text("الإضافات الخاصة بك (${userArticles.size + userQa.size + userQuiz.size})", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary) }
            items(userArticles, key = { "art_${it.id}" }) { art ->
                LuxuryCard {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("مقال (${art.sectionKey}): ${art.titleArabic}", style = MaterialTheme.typography.titleSmall)
                            Text(art.sourceReference, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        }
                        IconButton(onClick = { scope.launch { app.repository.deleteUserArticle(art.id) } }) { Icon(Icons.Default.Delete, "حذف") }
                    }
                }
            }
            items(userQa, key = { "qa_${it.id}" }) { q ->
                LuxuryCard {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("سؤال: ${q.questionArabic}", style = MaterialTheme.typography.titleSmall)
                            Text(q.sourceReference, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        }
                        IconButton(onClick = { scope.launch { app.repository.deleteUserQa(q.id) } }) { Icon(Icons.Default.Delete, "حذف") }
                    }
                }
            }
            items(userQuiz, key = { "qz_${it.id}" }) { qz ->
                LuxuryCard {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("اختبار: ${qz.questionArabic}", style = MaterialTheme.typography.titleSmall)
                            Text(qz.sourceReference, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        }
                        IconButton(onClick = { scope.launch { app.repository.deleteUserQuiz(qz.id) } }) { Icon(Icons.Default.Delete, "حذف") }
                    }
                }
            }
        }
    }

    if (activeDialog == "article") {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var source by remember { mutableStateOf("") }
        var section by remember { mutableStateOf("aqeedah") }
        AlertDialog(
            onDismissRequest = { activeDialog = null },
            title = { Text("إضافة مقال موثق") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("aqeedah" to "عقيدة", "fiqh" to "فقه", "seerah" to "سيرة", "history" to "تاريخ").forEach { (k, l) ->
                            FilterChip(selected = section == k, onClick = { section = k }, label = { Text(l) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("العنوان") })
                    OutlinedTextField(body, { body = it }, label = { Text("المحتوى") }, minLines = 3)
                    OutlinedTextField(source, { source = it }, label = { Text("المصدر الشرعي (إلزامي)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isBlank() || body.isBlank() || source.isBlank()) {
                        Toast.makeText(context, "يرجى إدخال العنوان والمحتوى والمصدر الشرعي", Toast.LENGTH_SHORT).show()
                    } else {
                        scope.launch {
                            app.repository.addArticle(ArticleEntity(sectionKey = section, categoryArabic = "محتوى مضاف", level = "beginner", orderIndex = 999, titleArabic = title, summaryArabic = body.take(80), contentArabic = body, evidenceArabic = "", sourceReference = source, isUserCreated = 1))
                            activeDialog = null
                        }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("إلغاء") } }
        )
    }

    if (activeDialog == "qa") {
        var q by remember { mutableStateOf("") }
        var a by remember { mutableStateOf("") }
        var src by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeDialog = null },
            title = { Text("إضافة سؤال وجواب موثق") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(q, { q = it }, label = { Text("السؤال") })
                    OutlinedTextField(a, { a = it }, label = { Text("الجواب") }, minLines = 3)
                    OutlinedTextField(src, { src = it }, label = { Text("المصدر (إلزامي)") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (q.isBlank() || a.isBlank() || src.isBlank()) {
                        Toast.makeText(context, "جميع الحقول مطلوبة", Toast.LENGTH_SHORT).show()
                    } else {
                        scope.launch {
                            app.repository.addQaItem(QaItemEntity(categoryArabic = "محتوى مضاف", questionArabic = q, answerArabic = a, evidenceArabic = "", differencesArabic = "", sourceReference = src, isUserCreated = 1))
                            activeDialog = null
                        }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("إلغاء") } }
        )
    }

    if (activeDialog == "quiz") {
        var q by remember { mutableStateOf("") }
        var o1 by remember { mutableStateOf("") }
        var o2 by remember { mutableStateOf("") }
        var o3 by remember { mutableStateOf("") }
        var src by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { activeDialog = null },
            title = { Text("إضافة سؤال اختبار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(q, { q = it }, label = { Text("السؤال") })
                    OutlinedTextField(o1, { o1 = it }, label = { Text("الخيار الصحيح") })
                    OutlinedTextField(o2, { o2 = it }, label = { Text("خيار 2") })
                    OutlinedTextField(o3, { o3 = it }, label = { Text("خيار 3") })
                    OutlinedTextField(src, { src = it }, label = { Text("المصدر") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (q.isBlank() || o1.isBlank() || o2.isBlank() || src.isBlank()) {
                        Toast.makeText(context, "أكمل السؤال والخيارات والمصدر", Toast.LENGTH_SHORT).show()
                    } else {
                        val arr = JSONArray(listOf(o1, o2, o3.ifBlank { "لا شيء مما سبق" }))
                        scope.launch {
                            app.repository.addQuizQuestion(QuizQuestionEntity(categoryKey = "quran", categoryArabic = "محتوى مضاف", difficulty = "beginner", questionArabic = q, optionsJson = arr.toString(), correctIndex = 0, explanationArabic = "مضاف من لوحة الإدارة", sourceReference = src, isUserCreated = 1))
                            activeDialog = null
                        }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { activeDialog = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun SettingsProfileScreen(app: IslamEncyclopediaApp, prefs: UserPrefs, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var emailInput by remember(prefs.userEmail) { mutableStateOf(prefs.userEmail) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) ReminderScheduler.scheduleFromPrefs(context, prefs)
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = app.repository.exportBackupJson(prefs.userName, prefs.userEmail)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                app.prefs.setLastSyncEpoch(System.currentTimeMillis())
                Toast.makeText(context, "تم حفظ ملف مزامنة التقدم بنجاح", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                    val cnt = app.repository.importBackupJson(raw)
                    app.prefs.setLastSyncEpoch(System.currentTimeMillis())
                    Toast.makeText(context, "تمت استعادة $cnt سجل تقدم", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "الإعدادات والحساب", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                LuxuryCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("المظهر (الوضع الليلي والنهاري)", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("system" to "تلقائي", "light" to "نهاري", "dark" to "ليلي").forEach { (k, l) ->
                                FilterChip(selected = prefs.themeMode == k, onClick = { scope.launch { app.prefs.setThemeMode(k) } }, label = { Text(l) })
                            }
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(Modifier.padding(14.dp)) {
                        Text("اللغة واتجاه الواجهة", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ar" to "العربية (RTL)", "fr" to "Français", "en" to "English").forEach { (k, l) ->
                                FilterChip(selected = prefs.language == k, onClick = { scope.launch { app.prefs.setLanguage(k) } }, label = { Text(l) })
                            }
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(Modifier.padding(14.dp)) {
                        Text("حجم الخط: ${(prefs.fontScale * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                        Slider(
                            value = prefs.fontScale,
                            onValueChange = { scope.launch { app.prefs.setFontScale(it) } },
                            valueRange = 0.85f..1.55f
                        )
                        Text(
                            "﴿إِنَّ هَٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = (20 * prefs.fontScale).sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            item {
                LuxuryCard {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("الإشعارات الدينية اليومية", style = MaterialTheme.typography.titleMedium)
                            Text("تذكير اختياري بالأذكار وآية اليوم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.dailyRemindersEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                scope.launch {
                                    app.prefs.setDailyReminders(enabled)
                                    ReminderScheduler.scheduleFromPrefs(context, prefs.copy(dailyRemindersEnabled = enabled))
                                }
                            }
                        )
                    }
                }
            }
            item {
                LuxuryCard(borderColor = GoldAccent.copy(alpha = 0.65f)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الملف الشخصي ومزامنة التقدم", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                        OutlinedTextField(nameInput, { nameInput = it }, label = { Text("الاسم") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(emailInput, { emailInput = it }, label = { Text("البريد الإلكتروني (اختياري)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(
                            onClick = {
                                scope.launch {
                                    app.prefs.setUserProfile(nameInput.trim(), emailInput.trim())
                                    Toast.makeText(context, "تم حفظ بيانات الحساب محلياً", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("حفظ الملف الشخصي") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { exportLauncher.launch("islam_encyclopedia_sync.json") }, modifier = Modifier.weight(1f)) {
                                Text("تصدير التقدم")
                            }
                            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.weight(1f)) {
                                Text("استعادة التقدم")
                            }
                        }
                        if (prefs.lastSyncEpoch > 0) {
                            val d = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(prefs.lastSyncEpoch))
                            Text("آخر مزامنة/نسخ احتياطي: $d", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        }
                    }
                }
            }
        }
    }
}
