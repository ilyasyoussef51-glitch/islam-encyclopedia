package com.islamencyclopedia.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.R
import com.islamencyclopedia.app.domain.LocalAppStrings
import com.islamencyclopedia.app.domain.Localization

// Luxury Islamic Color Palette: Emerald Green, Gold, Warm Ivory, Midnight Jade
val EmeraldPrimary = Color(0xFF0D5C46)
val EmeraldDeep = Color(0xFF083D2E)
val EmeraldSoft = Color(0xFF1A7A5E)
val EmeraldContainer = Color(0xFFDFF0E9)

val GoldAccent = Color(0xFFC99A2E)
val GoldLight = Color(0xFFE6C56A)
val GoldContainer = Color(0xFFF7EED2)

val IvoryBackground = Color(0xFFFAF8F3)
val IvorySurface = Color(0xFFFFFFFF)
val IvorySurfaceVariant = Color(0xFFF1EDE3)
val TextDark = Color(0xFF182420)
val TextMuted = Color(0xFF566862)
val BorderSoft = Color(0xFFE2D9C2)

val DarkBg = Color(0xFF0A1411)
val DarkSurface = Color(0xFF12231E)
val DarkSurfaceVariant = Color(0xFF1A312A)
val DarkText = Color(0xFFF4F1E8)
val DarkMuted = Color(0xFF9EB3AC)
val DarkBorder = Color(0xFF28463C)

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

val WarshFontFamily = FontFamily(
    Font(R.font.kfgqpc_warsh, FontWeight.Normal)
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldAccent,
    onSecondary = Color(0xFF1D1603),
    secondaryContainer = GoldContainer,
    onSecondaryContainer = Color(0xFF4A3706),
    tertiary = EmeraldSoft,
    background = IvoryBackground,
    onBackground = TextDark,
    surface = IvorySurface,
    onSurface = TextDark,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = TextMuted,
    outline = BorderSoft,
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF3FA886),
    onPrimary = Color(0xFF04261B),
    primaryContainer = Color(0xFF164234),
    onPrimaryContainer = Color(0xFFD0F0E3),
    secondary = GoldLight,
    onSecondary = Color(0xFF261C03),
    secondaryContainer = Color(0xFF3E3011),
    onSecondaryContainer = GoldLight,
    tertiary = Color(0xFF6BC4A6),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkBorder,
    error = Color(0xFFF2B8B5)
)

private fun scaledTypography(scale: Float): Typography = Typography(
    displayLarge = TextStyle(fontFamily = AmiriFontFamily, fontWeight = FontWeight.Bold, fontSize = (30 * scale).sp, lineHeight = (44 * scale).sp),
    headlineLarge = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = (24 * scale).sp, lineHeight = (34 * scale).sp),
    headlineMedium = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = (20 * scale).sp, lineHeight = (28 * scale).sp),
    titleLarge = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = (18 * scale).sp, lineHeight = (26 * scale).sp),
    titleMedium = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Medium, fontSize = (16 * scale).sp, lineHeight = (24 * scale).sp),
    titleSmall = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Medium, fontSize = (14 * scale).sp, lineHeight = (20 * scale).sp),
    bodyLarge = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Normal, fontSize = (16 * scale).sp, lineHeight = (26 * scale).sp),
    bodyMedium = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Normal, fontSize = (14 * scale).sp, lineHeight = (22 * scale).sp),
    bodySmall = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Normal, fontSize = (12 * scale).sp, lineHeight = (18 * scale).sp),
    labelLarge = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Bold, fontSize = (14 * scale).sp),
    labelMedium = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Medium, fontSize = (12 * scale).sp),
    labelSmall = TextStyle(fontFamily = TajawalFontFamily, fontWeight = FontWeight.Medium, fontSize = (11 * scale).sp)
)

@Composable
fun IslamEncyclopediaTheme(
    themeMode: String = "system",
    fontScale: Float = 1.0f,
    languageCode: String = "ar",
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colors = if (isDark) DarkColors else LightColors
    val typography = remember(fontScale) { scaledTypography(fontScale) }
    val strings = remember(languageCode) { Localization.forCode(languageCode) }
    val layoutDirection = if (languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            content = content
        )
    }
}
