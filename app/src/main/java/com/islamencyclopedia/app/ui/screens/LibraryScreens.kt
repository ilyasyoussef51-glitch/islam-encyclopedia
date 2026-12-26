package com.islamencyclopedia.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.AllahNameEntity
import com.islamencyclopedia.app.data.db.ArticleEntity
import com.islamencyclopedia.app.data.db.LearningLessonEntity
import com.islamencyclopedia.app.domain.LocalAppStrings
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray

@Composable
fun LibraryHubScreen(onNavigate: (String) -> Unit) {
    val strings = LocalAppStrings.current
    val items = listOf(
        Triple(strings.secAqeedah, "أركان الإيمان والتوحيد وأسماء الله الحسنى (99)", "aqeedah") to Icons.Default.AutoAwesome,
        Triple(strings.secLearnIslam, "مسار تعليمي من 4 مستويات و18 درساً تفاعلياً", "learn") to Icons.Default.School,
        Triple(strings.secHadith, "الكتب الستة وموطأ مالك والأربعون النووية", "hadith/ara-nawawi") to Icons.Default.FormatQuote,
        Triple(strings.secFiqh, "الأبواب السبعة والمذاهب الأربعة المقارنة", "fiqh") to Icons.Default.Balance,
        Triple(strings.secSeerah, "حياة النبي ﷺ كاملة من المولد إلى الوفاة والشمائل", "seerah") to Icons.Default.Mosque,
        Triple(strings.secProphets, "قصص جميع الأنبياء الـ25 المذكورين في القرآن", "prophets") to Icons.Default.HistoryEdu,
        Triple(strings.secHistory, "الخلفاء الراشدون، الأموية، العباسية، الأندلس والعلماء", "history") to Icons.Default.AccountBalance,
        Triple(strings.secQa, "أسئلة وأجوبة شرعية موثقة بالأدلة دون فتاوى آلية", "qa") to Icons.Default.QuestionAnswer,
        Triple(strings.secQuiz, "أكثر من 100 سؤال وتحدٍ مع نظام النقاط والإنجازات", "quiz") to Icons.Default.Quiz
    )
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = strings.navLibrary, subtitle = "الموسوعة العلمية الموثقة")
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { (info, icon) ->
                LuxuryCard(onClick = { onNavigate(info.third) }) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(46.dp).clip(CircleShape).background(EmeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, null, tint = EmeraldPrimary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(info.first, style = MaterialTheme.typography.titleMedium)
                            Text(info.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = GoldAccent)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AqeedahScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val articles by app.repository.observeArticles("aqeedah").collectAsState(initial = emptyList())
    val names by app.repository.observeAllahNames().collectAsState(initial = emptyList())

    var tab by remember { mutableIntStateOf(0) }
    var selectedArticle by remember { mutableStateOf<ArticleEntity?>(null) }
    var selectedName by remember { mutableStateOf<AllahNameEntity?>(null) }
    var nameSearch by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "العقيدة الإسلامية", subtitle = "دروس التوحيد وأسماء الله الحسنى", onBack = onBack)
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("للمبتدئين") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("للمتقدمين") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("الأسماء الحسنى (99)") })
        }

        if (tab == 2) {
            OutlinedTextField(
                value = nameSearch,
                onValueChange = { nameSearch = it },
                placeholder = { Text("ابحث في أسماء الله الحسنى...") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = EmeraldPrimary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(14.dp)
            )
            val filtered = names.filter {
                nameSearch.isBlank() || it.nameArabic.contains(nameSearch) ||
                    it.meaningArabic.contains(nameSearch) || it.transliteration.contains(nameSearch, ignoreCase = true)
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { n ->
                    LuxuryCard(onClick = { selectedName = n }) {
                        Column(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("${n.id}", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                            Spacer(Modifier.height(4.dp))
                            Text(n.nameArabic, fontFamily = AmiriFontFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary, textAlign = TextAlign.Center)
                            Text(n.transliteration, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else {
            val filtered = articles.filter { if (tab == 0) it.level == "beginner" else it.level != "beginner" }
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { art ->
                    ArticleSummaryCard(art) {
                        selectedArticle = art
                        scope.launch {
                            app.repository.recordHistory("article", "aqeedah_${art.id}", art.titleArabic, art.categoryArabic)
                        }
                    }
                }
            }
        }
    }

    selectedArticle?.let { art ->
        ArticleDetailSheet(app, art, onDismiss = { selectedArticle = null })
    }

    selectedName?.let { n ->
        ModalBottomSheet(onDismissRequest = { selectedName = null }) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(n.nameArabic, fontFamily = AmiriFontFamily, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                Text(n.transliteration, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                Spacer(Modifier.height(12.dp))
                Text(n.meaningArabic, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(n.meaningEnglish, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Surface(color = EmeraldContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(n.evidenceArabic, fontFamily = AmiriFontFamily, fontSize = 18.sp, modifier = Modifier.padding(12.dp), textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(10.dp))
                Text("تأمل: ${n.reflectionArabic}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                ActionIconRow(
                    onCopy = { copyText(context, n.nameArabic, "${n.nameArabic} (${n.transliteration}): ${n.meaningArabic}") },
                    onShare = { shareText(context, "${n.nameArabic}\n${n.meaningArabic}\n${n.evidenceArabic}\n— موسوعة الإسلام الشاملة") }
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
fun ArticleSummaryCard(art: ArticleEntity, onClick: () -> Unit) {
    LuxuryCard(onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(art.categoryArabic, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                if (art.isUserCreated == 1) {
                    Surface(color = GoldContainer, shape = RoundedCornerShape(8.dp)) {
                        Text("مضاف", style = MaterialTheme.typography.labelSmall, color = GoldAccent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(art.titleArabic, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(art.summaryArabic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            SourceBadge(art.sourceReference)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailSheet(app: IslamEncyclopediaApp, art: ArticleEntity, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bookmarked by remember { mutableStateOf(false) }

    LaunchedEffect(art.id) {
        bookmarked = app.repository.isBookmarked("article", "${art.sectionKey}_${art.id}")
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(art.categoryArabic, style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                ActionIconRow(
                    onCopy = { copyText(context, art.titleArabic, "${art.titleArabic}\n\n${art.contentArabic}\n\nالمصدر: ${art.sourceReference}") },
                    onShare = { shareText(context, "${art.titleArabic}\n\n${art.contentArabic}\n\n— ${art.sourceReference}") },
                    onBookmark = {
                        scope.launch {
                            bookmarked = app.repository.toggleBookmark("article", "${art.sectionKey}_${art.id}", art.titleArabic, art.summaryArabic)
                        }
                    },
                    isBookmarked = bookmarked
                )
            }
            Text(art.titleArabic, style = MaterialTheme.typography.headlineMedium, color = EmeraldPrimary)
            Spacer(Modifier.height(10.dp))
            Text(art.contentArabic, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
            if (art.evidenceArabic.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Surface(color = EmeraldContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("الدليل الشرعي", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                        Spacer(Modifier.height(4.dp))
                        Text(art.evidenceArabic, fontFamily = AmiriFontFamily, fontSize = 18.sp, lineHeight = 30.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            SourceBadge(art.sourceReference)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningPathScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lessons by app.repository.observeLessons().collectAsState(initial = emptyList())
    val progressList by app.repository.observeProgress().collectAsState(initial = emptyList())
    val completedSet = remember(progressList) {
        progressList.filter { it.itemType == "lesson" && it.isCompleted == 1 }.map { it.progressKey }.toSet()
    }
    var selectedLesson by remember { mutableStateOf<LearningLessonEntity?>(null) }

    val grouped = lessons.groupBy { it.levelNumber }
    val doneCount = lessons.count { "lesson_${it.id}" in completedSet }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "تعلم الإسلام من الصفر", subtitle = "مسار تدريجي من 4 مستويات", onBack = onBack)

        LuxuryCard(Modifier.fillMaxWidth().padding(14.dp), borderColor = GoldAccent.copy(alpha = 0.7f)) {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("نسبة إنجاز المسار التعليمي", style = MaterialTheme.typography.titleMedium)
                    Text("$doneCount / ${lessons.size}", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (lessons.isEmpty()) 0f else doneCount.toFloat() / lessons.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                    color = EmeraldPrimary,
                    trackColor = EmeraldContainer
                )
            }
        }

        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            grouped.toSortedMap().forEach { (level, levelLessons) ->
                item {
                    Text(
                        levelLessons.firstOrNull()?.levelTitleArabic ?: "المستوى $level",
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                items(levelLessons, key = { it.id }) { lesson ->
                    val isDone = "lesson_${lesson.id}" in completedSet
                    LuxuryCard(
                        onClick = { selectedLesson = lesson },
                        borderColor = if (isDone) EmeraldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                null,
                                tint = if (isDone) EmeraldPrimary else GoldAccent
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(lesson.titleArabic, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${lesson.durationMinutes} دقائق • ${lesson.objectivesArabic}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    selectedLesson?.let { lesson ->
        var selectedOption by remember(lesson.id) { mutableIntStateOf(-1) }
        var checked by remember(lesson.id) { mutableStateOf(false) }
        val options = remember(lesson.checkOptionsJson) {
            runCatching {
                val arr = JSONArray(lesson.checkOptionsJson)
                List(arr.length()) { arr.getString(it) }
            }.getOrDefault(emptyList())
        }

        ModalBottomSheet(onDismissRequest = { selectedLesson = null }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(lesson.levelTitleArabic, style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                Text(lesson.titleArabic, style = MaterialTheme.typography.headlineMedium, color = EmeraldPrimary)
                Spacer(Modifier.height(10.dp))
                Text(lesson.contentArabic, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
                Spacer(Modifier.height(12.dp))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("خطوات التطبيق العملي", style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(lesson.stepsArabic, style = MaterialTheme.typography.bodyMedium, lineHeight = 24.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Surface(color = EmeraldContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(lesson.evidenceArabic, fontFamily = AmiriFontFamily, fontSize = 18.sp, modifier = Modifier.padding(12.dp))
                }
                Spacer(Modifier.height(8.dp))
                SourceBadge(lesson.sourceReference)

                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text("اختبار الفهم السريع", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                Spacer(Modifier.height(6.dp))
                Text(lesson.checkQuestion, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))

                options.forEachIndexed { idx, opt ->
                    val bg = when {
                        checked && idx == lesson.checkCorrectIndex -> EmeraldContainer
                        checked && idx == selectedOption && idx != lesson.checkCorrectIndex -> Color(0xFFFFDAD6)
                        selectedOption == idx -> GoldContainer.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Surface(
                        onClick = { if (!checked) selectedOption = idx },
                        color = bg,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(opt, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (selectedOption == -1) {
                            Toast.makeText(context, "اختر إجابة أولاً", Toast.LENGTH_SHORT).show()
                        } else {
                            checked = true
                            if (selectedOption == lesson.checkCorrectIndex) {
                                scope.launch {
                                    app.repository.markLessonCompleted(lesson.id, lesson.levelNumber)
                                    Toast.makeText(context, "أحسنت! تم إتمام الدرس بنجاح", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "حاول مراجعة الإجابة الصحيحة المظللة بالأخضر", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text(if (checked && selectedOption == lesson.checkCorrectIndex) "تم إتمام الدرس" else "تحقق من الإجابة وأتم الدرس")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
