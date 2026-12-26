package com.islamencyclopedia.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.islamencyclopedia.app.IslamEncyclopediaApp
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.domain.LocalAppStrings
import com.islamencyclopedia.app.ui.screens.*
import com.islamencyclopedia.app.ui.theme.EmeraldDeep
import com.islamencyclopedia.app.ui.theme.EmeraldPrimary
import com.islamencyclopedia.app.ui.theme.GoldLight

@Composable
fun IslamEncyclopediaRoot(app: IslamEncyclopediaApp, prefs: UserPrefs) {
    val navController = rememberNavController()
    val strings = LocalAppStrings.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "home_tab"
    val audioState by app.audioPlayer.state.collectAsState()

    val topLevelRoutes = setOf("home_tab", "quran_tab", "library_tab", "worship_tab", "more_tab")
    val showBottomBar = currentRoute in topLevelRoutes

    val navItems = listOf(
        Triple("home_tab", strings.navHome, Icons.Default.Home),
        Triple("quran_tab", strings.navQuran, Icons.AutoMirrored.Filled.MenuBook),
        Triple("library_tab", strings.navLibrary, Icons.Default.LocalLibrary),
        Triple("worship_tab", strings.navWorship, Icons.Default.Mosque),
        Triple("more_tab", strings.navMore, Icons.Default.Menu)
    )

    fun navigateSmart(route: String) {
        if (route in topLevelRoutes) {
            navController.navigate(route) {
                popUpTo("home_tab") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    Scaffold(
        bottomBar = {
            Column {
                AnimatedVisibility(visible = audioState.isActive) {
                    Surface(
                        color = EmeraldDeep,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).clickable {
                                        navController.navigate("surah/${audioState.surahNumber}/${audioState.currentAyahNumber}")
                                    }
                                ) {
                                    Icon(Icons.Default.GraphicEq, null, tint = GoldLight, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            "${audioState.surahName} — آية ${audioState.currentAyahNumber}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        audioState.errorMessage?.let {
                                            Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFB4AB), maxLines = 1)
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { app.audioPlayer.previousAyah() }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.SkipPrevious, "السابقة", tint = Color.White)
                                    }
                                    IconButton(onClick = { app.audioPlayer.togglePlayPause() }, modifier = Modifier.size(36.dp).background(EmeraldPrimary, RoundedCornerShape(18.dp))) {
                                        Icon(if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "تشغيل/إيقاف", tint = GoldLight)
                                    }
                                    IconButton(onClick = { app.audioPlayer.nextAyah() }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.SkipNext, "التالية", tint = Color.White)
                                    }
                                    IconButton(onClick = { app.audioPlayer.stop() }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Close, "إغلاق", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                if (showBottomBar) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { (route, label, icon) ->
                            NavigationBarItem(
                                selected = currentRoute == route,
                                onClick = { navigateSmart(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home_tab",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home_tab") { HomeScreen(app, prefs, ::navigateSmart) }
            composable("quran_tab") {
                QuranHomeScreen(
                    app = app,
                    prefs = prefs,
                    onOpenSurah = { s, a -> navigateSmart("surah/$s/$a") },
                    onOpenWarshMushaf = { page -> navigateSmart("warsh_mushaf/$page") }
                )
            }
            composable("library_tab") { LibraryHubScreen(::navigateSmart) }
            composable("worship_tab") { WorshipHubScreen(::navigateSmart) }
            composable("more_tab") { MoreHubScreen(prefs, ::navigateSmart) }

            composable(
                "surah/{surahNumber}/{ayahNumber}",
                arguments = listOf(
                    navArgument("surahNumber") { type = NavType.IntType },
                    navArgument("ayahNumber") { type = NavType.IntType }
                )
            ) { entry ->
                SurahReaderScreen(
                    app = app,
                    prefs = prefs,
                    surahNumber = entry.arguments?.getInt("surahNumber") ?: 1,
                    initialAyah = entry.arguments?.getInt("ayahNumber") ?: 1,
                    onBack = { navController.popBackStack() },
                    onOpenWarshMushaf = { page -> navigateSmart("warsh_mushaf/$page") }
                )
            }

            composable(
                "warsh_mushaf/{page}",
                arguments = listOf(
                    navArgument("page") { type = NavType.IntType }
                )
            ) { entry ->
                WarshMushafPageScreen(
                    app = app,
                    prefs = prefs,
                    initialPage = entry.arguments?.getInt("page") ?: 1,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("aqeedah") { AqeedahScreen(app) { navController.popBackStack() } }
            composable("learn") { LearningPathScreen(app) { navController.popBackStack() } }

            composable(
                "hadith/{slug}",
                arguments = listOf(navArgument("slug") { type = NavType.StringType })
            ) { entry ->
                HadithScreen(
                    app = app,
                    initialCollection = entry.arguments?.getString("slug") ?: "ara-nawawi",
                    onBack = { navController.popBackStack() }
                )
            }

            composable("fiqh") { FiqhScreen(app) { navController.popBackStack() } }
            composable("seerah") { SeerahScreen(app) { navController.popBackStack() } }
            composable("prophets") { ProphetsScreen(app) { navController.popBackStack() } }
            composable("history") { HistoryScreen(app) { navController.popBackStack() } }
            composable("prayer") { PrayerTimesScreen(app, prefs) { navController.popBackStack() } }

            composable(
                "adhkar/{category}",
                arguments = listOf(navArgument("category") { type = NavType.StringType })
            ) { entry ->
                AdhkarScreen(
                    app = app,
                    prefs = prefs,
                    initialCategory = entry.arguments?.getString("category") ?: "morning",
                    onBack = { navController.popBackStack() }
                )
            }

            composable("qa") { QaScreen(app) { navController.popBackStack() } }
            composable("quiz") { QuizScreen(app) { navController.popBackStack() } }
            composable("search") { GlobalSearchScreen(app, ::navigateSmart) { navController.popBackStack() } }
            composable("favorites") { FavoritesHistoryScreen(app, ::navigateSmart) { navController.popBackStack() } }
            composable("downloads") { DownloadManagerScreen(app, prefs) { navController.popBackStack() } }
            composable("admin") { ContentAdminScreen(app, prefs) { navController.popBackStack() } }
            composable("settings") { SettingsProfileScreen(app, prefs) { navController.popBackStack() } }
        }
    }
}
