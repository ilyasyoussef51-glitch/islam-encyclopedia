package com.islamencyclopedia.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.QaItemEntity
import com.islamencyclopedia.app.data.db.QuizQuestionEntity
import com.islamencyclopedia.app.domain.ArabicTextNormalizer
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch
import org.json.JSONArray

@Composable
fun QaScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val items by app.repository.observeQaItems().collectAsState(initial = emptyList())
    var search by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("الكل") }
    var expandedId by remember { mutableIntStateOf(-1) }

    val categories = remember(items) { listOf("الكل") + items.map { it.categoryArabic }.distinct() }
    val filtered = items.filter {
        (selectedCat == "الكل" || it.categoryArabic == selectedCat) &&
            (search.isBlank() || ArabicTextNormalizer.matches(it.questionArabic, search) || ArabicTextNormalizer.matches(it.answerArabic, search))
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "الأسئلة والأجوبة", subtitle = "مكتبة موثقة بالأدلة والمصادر", onBack = onBack)

        // Scholarly Disclaimer Banner
        Surface(color = GoldContainer.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth().padding(14.dp), shape = RoundedCornerShape(12.dp)) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, null, tint = GoldAccent)
                Spacer(Modifier.width(8.dp))
                Text(
                    "تنبيه شرعي: هذه المكتبة مرجعية تعليمية موثقة، ولا تصدر الموسوعة أي فتاوى آلية بالذكاء الاصطناعي. يُرجى سؤال أهل العلم الثقات في المسائل الخاصة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF4A3706)
                )
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ابحث عن سؤال أو حكم شرعي...") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = EmeraldPrimary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
        )

        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { c ->
                FilterChip(selected = selectedCat == c, onClick = { selectedCat = c }, label = { Text(c) })
            }
        }

        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { q: QaItemEntity ->
                val expanded = expandedId == q.id
                LuxuryCard(onClick = { expandedId = if (expanded) -1 else q.id }) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(q.categoryArabic, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = EmeraldPrimary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(q.questionArabic, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (expanded) {
                            Spacer(Modifier.height(10.dp))
                            Text(q.answerArabic, style = MaterialTheme.typography.bodyLarge, lineHeight = 26.sp)
                            if (q.evidenceArabic.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(color = EmeraldContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text("الدليل: ${q.evidenceArabic}", fontFamily = AmiriFontFamily, fontSize = 17.sp, modifier = Modifier.padding(10.dp))
                                }
                            }
                            if (q.differencesArabic.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("الاختلاف الفقهي: ${q.differencesArabic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                SourceBadge(q.sourceReference, modifier = Modifier.weight(1f))
                                ActionIconRow(
                                    onCopy = { copyText(context, "سؤال وجواب", "س: ${q.questionArabic}\nج: ${q.answerArabic}\nالمصدر: ${q.sourceReference}") },
                                    onShare = { shareText(context, "س: ${q.questionArabic}\nج: ${q.answerArabic}\n— ${q.sourceReference}") },
                                    onBookmark = {
                                        scope.launch { app.repository.toggleBookmark("qa", q.id.toString(), q.questionArabic, q.answerArabic.take(120)) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val totalPoints by app.repository.observeTotalQuizPoints().collectAsState(initial = 0)
    val achievements by app.repository.observeAchievements().collectAsState(initial = emptyList())
    val attempts by app.repository.observeQuizAttempts().collectAsState(initial = emptyList())

    var mode by remember { mutableStateOf("setup") } // setup, playing, summary
    var selectedCat by remember { mutableStateOf("all") }
    var selectedDiff by remember { mutableStateOf("beginner") }
    var session by remember { mutableStateOf<List<QuizQuestionEntity>>(emptyList()) }
    var currentIdx by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableIntStateOf(-1) }
    var answered by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var earnedPoints by remember { mutableIntStateOf(0) }

    val cats = listOf(
        "all" to "شامل",
        "quran" to "القرآن الكريم",
        "aqeedah" to "العقيدة",
        "fiqh" to "الفقه",
        "seerah" to "السيرة",
        "history" to "التاريخ",
        "prophets_hadith" to "الأنبياء والحديث"
    )
    val diffs = listOf("beginner" to "مبتدئ", "intermediate" to "متوسط", "advanced" to "متقدم", "all" to "الكل")

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "الاختبارات والمسابقات", subtitle = "النقاط الكلية: $totalPoints نقطة", onBack = onBack)

        when (mode) {
            "setup" -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    LuxuryCard(borderColor = GoldAccent) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceAround) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$totalPoints", style = MaterialTheme.typography.headlineLarge, color = EmeraldPrimary)
                                Text("نقطة خبرة", style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${attempts.size}", style = MaterialTheme.typography.headlineLarge, color = GoldAccent)
                                Text("اختبار مكتمل", style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${achievements.count { it.unlockedAt > 0 }}/${achievements.size}", style = MaterialTheme.typography.headlineLarge, color = EmeraldPrimary)
                                Text("إنجازات", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item {
                    Text("اختر القسم", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cats) { (k, lbl) ->
                            FilterChip(selected = selectedCat == k, onClick = { selectedCat = k }, label = { Text(lbl) })
                        }
                    }
                }
                item {
                    Text("اختر المستوى", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        diffs.forEach { (k, lbl) ->
                            FilterChip(selected = selectedDiff == k, onClick = { selectedDiff = k }, label = { Text(lbl) })
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            scope.launch {
                                val qs = app.repository.getQuizSession(selectedCat, selectedDiff, 10)
                                if (qs.isNotEmpty()) {
                                    session = qs
                                    currentIdx = 0
                                    score = 0
                                    selectedOption = -1
                                    answered = false
                                    mode = "playing"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text("ابدأ المسابقة (10 أسئلة)")
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("الأوسمة والإنجازات", style = MaterialTheme.typography.titleLarge, color = EmeraldPrimary)
                }
                items(achievements, key = { it.code }) { ach ->
                    val unlocked = ach.unlockedAt > 0
                    LuxuryCard(borderColor = if (unlocked) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                null,
                                tint = if (unlocked) GoldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ach.titleArabic, style = MaterialTheme.typography.titleSmall)
                                Text(ach.descriptionArabic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("+${ach.points}", style = MaterialTheme.typography.labelLarge, color = if (unlocked) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            "playing" -> {
                val q = session.getOrNull(currentIdx) ?: return@Column
                val options = remember(q.id) {
                    runCatching {
                        val arr = JSONArray(q.optionsJson)
                        List(arr.length()) { arr.getString(it) }
                    }.getOrDefault(emptyList())
                }
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("سؤال ${currentIdx + 1} من ${session.size}", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                        Text(q.categoryArabic, style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                    }
                    LinearProgressIndicator(
                        progress = { (currentIdx + 1f) / session.size },
                        modifier = Modifier.fillMaxWidth(),
                        color = EmeraldPrimary
                    )
                    LuxuryCard {
                        Text(
                            q.questionArabic,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(18.dp),
                            lineHeight = 32.sp
                        )
                    }
                    options.forEachIndexed { idx, opt ->
                        val bg = when {
                            answered && idx == q.correctIndex -> EmeraldContainer
                            answered && idx == selectedOption && idx != q.correctIndex -> Color(0xFFFFDAD6)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            onClick = {
                                if (!answered) {
                                    selectedOption = idx
                                    answered = true
                                    if (idx == q.correctIndex) score++
                                }
                            },
                            color = bg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (answered && idx == q.correctIndex) EmeraldPrimary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(opt, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(14.dp))
                        }
                    }
                    if (answered) {
                        Surface(color = GoldContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    if (selectedOption == q.correctIndex) "إجابة صحيحة!" else "إجابة خاطئة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selectedOption == q.correctIndex) EmeraldDeep else Color(0xFF8C1D18)
                                )
                                Text(q.explanationArabic, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(4.dp))
                                SourceBadge(q.sourceReference)
                            }
                        }
                        Button(
                            onClick = {
                                if (currentIdx < session.lastIndex) {
                                    currentIdx++
                                    selectedOption = -1
                                    answered = false
                                } else {
                                    scope.launch {
                                        earnedPoints = app.repository.saveQuizAttempt(selectedCat, selectedDiff, score, session.size)
                                        mode = "summary"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text(if (currentIdx < session.lastIndex) "السؤال التالي" else "عرض النتيجة")
                        }
                    }
                }
            }

            "summary" -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.EmojiEvents, null, tint = GoldAccent, modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(12.dp))
                Text("أتممت المسابقة!", style = MaterialTheme.typography.headlineLarge, color = EmeraldPrimary)
                Spacer(Modifier.height(8.dp))
                Text("$score / ${session.size}", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
                Text("النقاط المكتسبة: +$earnedPoints نقطة", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { mode = "setup" },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("العودة إلى المسابقات والإنجازات")
                }
            }
        }
    }
}
