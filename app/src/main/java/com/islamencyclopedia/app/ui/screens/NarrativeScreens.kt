package com.islamencyclopedia.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.db.ArticleEntity
import com.islamencyclopedia.app.data.db.ProphetStoryEntity
import com.islamencyclopedia.app.ui.components.*
import com.islamencyclopedia.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SeerahScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val articles by app.repository.observeArticles("seerah").collectAsState(initial = emptyList())
    var selectedPhase by remember { mutableStateOf("الكل") }
    var selectedArticle by remember { mutableStateOf<ArticleEntity?>(null) }
    val phases = listOf("الكل", "العهد المكي وبداية الوحي", "الهجرة وبناء الدولة", "الغزوات والأحداث الكبرى", "ختام الرسالة والشمائل")

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "السيرة النبوية", subtitle = "حياة النبي ﷺ كاملة وشمائله", onBack = onBack)
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(phases) { p ->
                FilterChip(selected = selectedPhase == p, onClick = { selectedPhase = p }, label = { Text(p) })
            }
        }
        val filtered = articles.filter { selectedPhase == "الكل" || it.categoryArabic == selectedPhase }
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { art ->
                ArticleSummaryCard(art) {
                    selectedArticle = art
                    scope.launch { app.repository.recordHistory("article", "seerah_${art.id}", art.titleArabic, art.categoryArabic) }
                }
            }
        }
    }
    selectedArticle?.let { ArticleDetailSheet(app, it, onDismiss = { selectedArticle = null }) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProphetsScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stories by app.repository.observeProphetStories().collectAsState(initial = emptyList())
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<ProphetStoryEntity?>(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "قصص الأنبياء", subtitle = "25 نبياً ورسولاً مذكورين في القرآن", onBack = onBack)
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ابحث عن نبي...") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = EmeraldPrimary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        )
        val filtered = stories.filter {
            search.isBlank() || it.nameArabic.contains(search) || it.titleArabic.contains(search)
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { p ->
                LuxuryCard(onClick = {
                    selected = p
                    scope.launch { app.repository.recordHistory("prophet", p.id.toString(), p.nameArabic, p.titleArabic) }
                }) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        AyahNumberBadge(p.orderIndex)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.nameArabic, style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                            Text(p.titleArabic, style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                            Text(p.summaryArabic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    selected?.let { p ->
        var bookmarked by remember(p.id) { mutableStateOf(false) }
        LaunchedEffect(p.id) { bookmarked = app.repository.isBookmarked("prophet", p.id.toString()) }

        ModalBottomSheet(onDismissRequest = { selected = null }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(p.eraArabic, style = MaterialTheme.typography.labelSmall, color = EmeraldDeep, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    ActionIconRow(
                        onCopy = { copyText(context, p.nameArabic, "${p.nameArabic}: ${p.titleArabic}\n\n${p.storyContentArabic}\n\n${p.lessonsLearnedArabic}") },
                        onShare = { shareText(context, "${p.nameArabic} — ${p.titleArabic}\n\n${p.storyContentArabic}\n\n${p.sourceReference}") },
                        onBookmark = {
                            scope.launch { bookmarked = app.repository.toggleBookmark("prophet", p.id.toString(), p.nameArabic, p.titleArabic) }
                        },
                        isBookmarked = bookmarked
                    )
                }
                Text(p.nameArabic, style = MaterialTheme.typography.headlineMedium, color = EmeraldPrimary)
                Text(p.titleArabic, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                Spacer(Modifier.height(10.dp))
                Text(p.storyContentArabic, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp)
                Spacer(Modifier.height(12.dp))
                Surface(color = EmeraldContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("آيات قرآنية من القصة", style = MaterialTheme.typography.labelLarge, color = EmeraldDeep)
                        Spacer(Modifier.height(4.dp))
                        Text(p.quranVersesArabic, fontFamily = AmiriFontFamily, fontSize = 18.sp, lineHeight = 30.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(color = GoldContainer.copy(alpha = 0.45f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("أحاديث وآثار صحيحة", style = MaterialTheme.typography.labelLarge, color = GoldAccent)
                        Spacer(Modifier.height(4.dp))
                        Text(p.hadithReferencesArabic, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("الدروس والعبر المستفادة", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                Spacer(Modifier.height(4.dp))
                Text(p.lessonsLearnedArabic, style = MaterialTheme.typography.bodyMedium, lineHeight = 24.sp)
                Spacer(Modifier.height(10.dp))
                SourceBadge(p.sourceReference)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun HistoryScreen(app: IslamEncyclopediaApp, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val articles by app.repository.observeArticles("history").collectAsState(initial = emptyList())
    var selectedCat by remember { mutableStateOf("الكل") }
    var selectedArticle by remember { mutableStateOf<ArticleEntity?>(null) }

    val cats = listOf("الكل", "الخلفاء الراشدون", "الدولة الأموية", "الدولة العباسية", "تاريخ الأندلس", "الحضارة الإسلامية", "العلماء المسلمون", "الإنجازات العلمية الإسلامية")

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EncyclopediaTopBar(title = "التاريخ الإسلامي", subtitle = "الحضارة والأندلس والعلماء والمنجزات", onBack = onBack)
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cats) { c ->
                FilterChip(selected = selectedCat == c, onClick = { selectedCat = c }, label = { Text(c) })
            }
        }
        val filtered = articles.filter { selectedCat == "الكل" || it.categoryArabic == selectedCat }
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filtered, key = { it.id }) { art ->
                ArticleSummaryCard(art) {
                    selectedArticle = art
                    scope.launch { app.repository.recordHistory("article", "history_${art.id}", art.titleArabic, art.categoryArabic) }
                }
            }
        }
    }
    selectedArticle?.let { ArticleDetailSheet(app, it, onDismiss = { selectedArticle = null }) }
}
