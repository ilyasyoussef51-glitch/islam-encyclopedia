package com.islamencyclopedia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.islamencyclopedia.app.data.prefs.UserPrefs
import com.islamencyclopedia.app.ui.navigation.IslamEncyclopediaRoot
import com.islamencyclopedia.app.ui.theme.IslamEncyclopediaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as IslamEncyclopediaApp
        setContent {
            val prefs by app.prefs.prefsFlow.collectAsState(initial = UserPrefs())
            IslamEncyclopediaTheme(
                themeMode = prefs.themeMode,
                fontScale = prefs.fontScale,
                languageCode = prefs.language
            ) {
                IslamEncyclopediaRoot(app = app, prefs = prefs)
            }
        }
    }
}
