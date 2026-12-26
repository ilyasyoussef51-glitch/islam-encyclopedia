package com.islamencyclopedia.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.ArticleEntity
import com.islamencyclopedia.app.data.db.FiqhComparisonEntity
import com.islamencyclopedia.app.data.db.HadithEntity
import com.islamencyclopedia.app.domain.ArabicTextNormalizer
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithScreen(
    app: IslamEncyclopediaApp,
    initialCollection: String = "ara-nawawi",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val collections by app.repository.observeHadithCollections().collectAsState(initial = emptyList())
    val downloadStates by app.downloadManager.states.collectAsState()

    var selectedSlug by remember { mutableStateOf(initialCollection) }
    var hadiths by remember { mutableStateOf<List<HadithEntity>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selectedGradeFilter by remember { mutableStateOf("الكل") }
    var selectedHadith by remember { mutableStateOf<HadithEntity?>(null) }

    val dlKey = "hadith_$selectedSlug"
    val dlState = downloadStates[dlKey]

    LaunchedEffect(selectedSlug, dlState?.isCompleted) {
        hadiths = app.repository.getHadithsByCollection(selectedSlug)
    }

    val currentCollection = collections.firstOrNull { it.slug == selectedSlug }
    val filtered = remember(hadiths, query, selectedGradeFilter) {
        hadiths.filter { h ->
            val gradeOk = selectedGradeFilter == "الكل" || h.gradeArabic.contains(selectedGradeFilter)
            val queryOk = query.isBlank() ||
                ArabicTextNormalizer.matches(h.textArabic, query) ||
                ArabicTextNormalizer.matches(h.narratorArabic, query) ||
                ArabicTextNormalizer.matches(h.chapterArabic, query)
            gradeOk && queryOk
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(
            title = "الحديث النبوي",
            subtitle = currentCollection?.titleArabic ?: "الكتب المعتمدة",
            onBack = onBack,
            actions = {
                currentCollection?.let { col ->
                    if (col.isFullyDownloaded == 0) {
                        IconButton(onClick = {
                            app.downloadManager.downloadFullHadithCollection(col)
                            Toast.makeText(context, "بدأ تحميل ${col.titleArabic} كاملاً...", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.Download, "تحميل الكتاب كاملاً")
                        }
                    }
                }
            }
        )

        // Collection Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(collections, key = { it.slug }) { col ->
                FilterChip(
                    selected = selectedSlug == col.slug,
                    onClick = { selectedSlug = col.slug },
                    label = { Text(col.titleArabic) }
                )
            }
        }

        if (dlState?.isDownloading == true) {
            LinearProgressIndicator(progress = { dlState.progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), color = EmeraldPrimary)
            Text("جارٍ تحميل الكتاب كاملاً للاستخدام دون إنترنت...", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = EmeraldPrimary)
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("ابحث باللفظ أو الراوي أو الموضوع...") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = EmeraldPrimary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
        )

        // Grade Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("الكل", "صحيح", "حسن", "موطأ")) { g ->
                FilterChip(selected = selectedGradeFilter == g, onClick = { selectedGradeFilter = g }, label = { Text(g) })
            }
        }

        currentCollection?.let { col ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${col.authorArabic} • المعروض: ${filtered.size} حديث",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (col.isFullyDownloaded == 1) "محمّل كاملاً" else "مختارات دون إنترنت",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (col.isFullyDownloaded == 1) EmeraldPrimary else GoldAccent
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { h ->
                LuxuryCard(onClick = { selectedHadith = h }) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(h.gradeArabic, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Text("رقم ${h.hadithNumber}", style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            h.textArabic,
                            fontFamily = AmiriFontFamily,
                            fontSize = 18.sp,
                            lineHeight = 32.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(8.dp))
                        SourceBadge(h.referenceText)
                    }
                }
            }
        }
    }

    selectedHadith?.let { h ->
        var bookmarked by remember(h.id) { mutableStateOf(false) }
        LaunchedEffect(h.id) { bookmarked = app.repository.isBookmarked("hadith", h.id.toString()) }

        ModalBottomSheet(onDismissRequest = { selectedHadith = null }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                        Text("${h.gradeArabic} — ${h.graderName}", style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    ActionIconRow(
                        onCopy = { copyText(context, "حديث", "${h.textArabic}\n${h.referenceText} (${h.gradeArabic})") },
                        onShare = { shareText(context, "${h.textArabic}\n— ${h.referenceText}\nدرجة الصحة: ${h.gradeArabic}") },
                        onBookmark = {
                            scope.launch {
                                bookmarked = app.repository.toggleBookmark("hadith", h.id.toString(), h.referenceText, h.textArabic.take(120))
                            }
                        },
                        isBookmarked = bookmarked
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(h.textArabic, fontFamily = AmiriFontFamily, fontSize = 20.sp, lineHeight = 36.sp)
                if (h.narratorArabic.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("الراوي المستخلص: ${h.narratorArabic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (h.sharhArabic.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(color = GoldContainer.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("شرح الحديث وفوائده", style = MaterialTheme.typography.titleSmall, color = GoldAccent)
                            Spacer(Modifier.height(4.dp))
                            Text(h.sharhArabic, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SourceBadge(h.referenceText)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun FiqhScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val articles by app.repository.observeArticles("fiqh").collectAsState(initial = emptyList())
    val comparisons by app.repository.observeFiqhComparisons().collectAsState(initial = emptyList())

    var tab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var selectedArticle by remember { mutableStateOf<ArticleEntity?>(null) }

    val categories = listOf("الكل", "فقه الطهارة", "فقه الصلاة", "فقه الصيام", "فقه الزكاة", "فقه الحج والعمرة", "فقه الأسرة والزواج", "فقه المعاملات")

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "الفقه الإسلامي", subtitle = "الأبواب الفقهية والمذاهب الأربعة", onBack = onBack)
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("الأبواب الفقهية") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("المذاهب الأربعة المقارنة") })
        }

        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
            }
        }

        if (tab == 0) {
            val filtered = articles.filter { selectedCategory == "الكل" || it.categoryArabic == selectedCategory }
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { art ->
                    ArticleSummaryCard(art) { selectedArticle = art }
                }
            }
        } else {
            val filtered = comparisons.filter { selectedCategory == "الكل" || it.chapterArabic == selectedCategory }
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.id }) { cmp ->
                    FiqhComparisonCard(cmp)
                }
            }
        }
    }

    selectedArticle?.let { art ->
        ArticleDetailSheet(app, art, onDismiss = { selectedArticle = null })
    }
}

@Composable
private fun FiqhComparisonCard(cmp: FiqhComparisonEntity) {
    val context = LocalContext.current
    LuxuryCard(borderColor = GoldAccent.copy(alpha = 0.55f)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(cmp.chapterArabic, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                ActionIconRow(
                    onCopy = {
                        copyText(
                            context, cmp.issueTitleArabic,
                            "${cmp.issueTitleArabic}\nالحنفي: ${cmp.hanafiView}\nالمالكي: ${cmp.malikiView}\nالشافعي: ${cmp.shafiiView}\nالحنبلي: ${cmp.hanbaliView}\nالمصدر: ${cmp.sourceReference}"
                        )
                    },
                    onShare = {
                        shareText(
                            context,
                            "${cmp.issueTitleArabic}\n• الحنفي: ${cmp.hanafiView}\n• المالكي: ${cmp.malikiView}\n• الشافعي: ${cmp.shafiiView}\n• الحنبلي: ${cmp.hanbaliView}\nالدليل: ${cmp.evidenceArabic}"
                        )
                    }
                )
            }
            Text(cmp.issueTitleArabic, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(cmp.summaryArabic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))

            MadhhabRow("المذهب الحنفي", cmp.hanafiView, Color(0xFF0D5C46))
            MadhhabRow("المذهب المالكي", cmp.malikiView, Color(0xFF9C721A))
            MadhhabRow("المذهب الشافعي", cmp.shafiiView, Color(0xFF28666E))
            MadhhabRow("المذهب الحنبلي", cmp.hanbaliView, Color(0xFF5A4E2A))

            Spacer(Modifier.height(8.dp))
            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text("الأدلة: ${cmp.evidenceArabic}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text("سبب الخلاف: ${cmp.reasonOfDifference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
            SourceBadge(cmp.sourceReference)
        }
    }
}

@Composable
private fun MadhhabRow(title: String, view: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp), modifier = Modifier.width(102.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(view, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}
