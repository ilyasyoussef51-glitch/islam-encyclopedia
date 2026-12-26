package com.islamencyclopedia.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.domain.TajweedRule
import com.islamencyclopedia.app.ui.theme.AmiriFontFamily
import com.islamencyclopedia.app.ui.theme.TajawalFontFamily

// Dar Al-Maarifah Tajweed Mushaf authentic colors
val MushafOuterParchmentLight = Color(0xFFE5DEC9)
val MushafInnerParchmentLight = Color(0xFFF7F3E7)
val MushafHeaderTabLight = Color(0xFFDDE5DC)
val MushafGreenBorder = Color(0xFF157A4B)
val MushafGreenDeep = Color(0xFF0E5A36)
val MushafGoldTrim = Color(0xFFC89B2D)
val MushafGoldSoft = Color(0xFFE8CE7B)

val MushafOuterParchmentDark = Color(0xFF09120E)
val MushafInnerParchmentDark = Color(0xFF11201A)
val MushafHeaderTabDark = Color(0xFF183127)

/**
 * Exact Dar Al-Maarifah-style Surah title cartouche:
 * - Emerald & gold ornate arabesque strip
 * - Right circular medallion: ترتيبها + surah number
 * - Center ivory oval cartouche: Arabic surah name
 * - Left circular medallion: آياتها + ayah count
 * - Optional Bismillah directly below
 */
@Composable
fun TajweedSurahBanner(
    nameArabic: String,
    surahNumber: Int,
    ayahCount: Int,
    showBismillah: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val cartoucheBg = if (isDark) Color(0xFF193026) else Color(0xFFFAF6EC)
    val titleColor = if (isDark) Color(0xFFF2EBDC) else Color(0xFF1B1914)

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.2.dp, MushafGoldTrim, RoundedCornerShape(6.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(MushafGreenDeep, MushafGreenBorder, MushafGreenDeep)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle diamond geometric lattice behind cartouche
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 22f
                val cols = (size.width / step).toInt() + 1
                val cy = size.height / 2f
                for (i in 0..cols) {
                    val cx = i * step
                    val p = Path().apply {
                        moveTo(cx, cy - 16f)
                        lineTo(cx + 11f, cy)
                        lineTo(cx, cy + 16f)
                        lineTo(cx - 11f, cy)
                        close()
                    }
                    drawPath(p, MushafGoldSoft.copy(alpha = 0.28f), style = Stroke(width = 1.2f))
                }
                drawLine(MushafGoldTrim, Offset(0f, 3f), Offset(size.width, 3f), strokeWidth = 1.8f)
                drawLine(MushafGoldTrim, Offset(0f, size.height - 3f), Offset(size.width, size.height - 3f), strokeWidth = 1.8f)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Right medallion (in RTL first item sits on the right): ترتيبها
                SurahMedallion(topLabel = "ترتيبها", value = surahNumber.toString())

                // Center oval title cartouche
                Surface(
                    color = cartoucheBg,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, MushafGoldTrim),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = nameArabic,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Left medallion: آياتها
                SurahMedallion(topLabel = "آياتها", value = ayahCount.toString())
            }
        }

        if (showBismillah) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 21.sp,
                color = if (isDark) Color(0xFFE7DFCE) else Color(0xFF1F1C16),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(3.dp))
        }
    }
}

@Composable
private fun SurahMedallion(topLabel: String, value: String) {
    Box(
        modifier = Modifier
            .size(39.dp)
            .clip(CircleShape)
            .background(MushafGreenDeep)
            .border(1.5.dp, MushafGoldSoft, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                text = topLabel,
                fontFamily = TajawalFontFamily,
                fontSize = 7.sp,
                lineHeight = 8.sp,
                color = MushafGoldSoft,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                fontFamily = TajawalFontFamily,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Top printed Mushaf header tabs sitting directly on top of the emerald border:
 * Right tab: حزب X  |  Left tab: سورة ... <num>
 */
@Composable
fun MushafTopTabs(
    surahName: String,
    surahNumber: Int,
    hizbNumber: Int,
    juzNumber: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val tabBg = if (isDark) MushafHeaderTabDark else MushafHeaderTabLight
    val tabText = if (isDark) MushafGoldSoft else Color(0xFF184830)

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        // Right in RTL: Hizb tab
        Surface(
            color = tabBg,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
            border = BorderStroke(1.dp, MushafGreenBorder.copy(alpha = 0.6f))
        ) {
            Text(
                text = "حزب $hizbNumber • جزء $juzNumber",
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = tabText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
        // Left in RTL: Surah name & number tab
        Surface(
            color = tabBg,
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
            border = BorderStroke(1.dp, MushafGreenBorder.copy(alpha = 0.6f))
        ) {
            Text(
                text = "$surahName $surahNumber",
                fontFamily = TajawalFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = tabText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

/**
 * Custom Canvas emerald-green & gold braided border replicating the printed
 * Dar Al-Maarifah Tajweed Mushaf page frame.
 */
@Composable
fun MushafGreenGoldFrame(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val innerBg = if (isDark) MushafInnerParchmentDark else MushafInnerParchmentLight

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(innerBg)
    ) {
        // Braided emerald & gold border drawn cleanly around the edges
        Canvas(modifier = Modifier.matchParentSize()) {
            val outerStroke = 14f
            val half = outerStroke / 2f
            val w = size.width
            val h = size.height

            // Outer gold hairline
            drawRect(MushafGoldTrim, Offset(0.5f, 0.5f), Size(w - 1f, h - 1f), style = Stroke(width = 1.6f))
            // Thick emerald braided band
            drawRect(MushafGreenBorder, Offset(half, half), Size(w - outerStroke, h - outerStroke), style = Stroke(width = outerStroke))

            // White/gold geometric chain ticks along top & bottom edges
            val step = 18f
            var x = 18f
            while (x < w - 18f) {
                drawCircle(MushafGoldSoft.copy(alpha = 0.85f), radius = 2.6f, center = Offset(x, half))
                drawCircle(MushafGoldSoft.copy(alpha = 0.85f), radius = 2.6f, center = Offset(x, h - half))
                drawLine(Color.White.copy(alpha = 0.35f), Offset(x + 9f, 2f), Offset(x + 9f, outerStroke - 2f), strokeWidth = 1.1f)
                drawLine(Color.White.copy(alpha = 0.35f), Offset(x + 9f, h - outerStroke + 2f), Offset(x + 9f, h - 2f), strokeWidth = 1.1f)
                x += step
            }
            // Side vertical braided ticks
            var y = 18f
            while (y < h - 18f) {
                drawCircle(MushafGoldSoft.copy(alpha = 0.85f), radius = 2.6f, center = Offset(half, y))
                drawCircle(MushafGoldSoft.copy(alpha = 0.85f), radius = 2.6f, center = Offset(w - half, y))
                drawLine(Color.White.copy(alpha = 0.35f), Offset(2f, y + 9f), Offset(outerStroke - 2f, y + 9f), strokeWidth = 1.1f)
                drawLine(Color.White.copy(alpha = 0.35f), Offset(w - outerStroke + 2f, y + 9f), Offset(w - 2f, y + 9f), strokeWidth = 1.1f)
                y += step
            }

            // Inner gold & emerald double frame lines
            drawRect(MushafGoldTrim, Offset(outerStroke + 2f, outerStroke + 2f), Size(w - (outerStroke + 2f) * 2, h - (outerStroke + 2f) * 2), style = Stroke(width = 1.6f))
            drawRect(MushafGreenDeep.copy(alpha = 0.55f), Offset(outerStroke + 5f, outerStroke + 5f), Size(w - (outerStroke + 5f) * 2, h - (outerStroke + 5f) * 2), style = Stroke(width = 0.9f))

            // Four corner gold rosette squares
            val corners = listOf(
                Offset(half, half),
                Offset(w - half, half),
                Offset(half, h - half),
                Offset(w - half, h - half)
            )
            for (c in corners) {
                drawCircle(MushafGreenDeep, radius = 8f, center = c)
                rotate(45f, pivot = c) {
                    drawRect(MushafGoldSoft, Offset(c.x - 4.2f, c.y - 4.2f), Size(8.4f, 8.4f))
                }
                drawCircle(MushafGreenDeep, radius = 2.2f, center = c)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            content = content
        )
    }
}

/**
 * Right-side word-meanings margin column matching the Dar Al-Maarifah printed page.
 */
@Composable
fun MushafWordMeaningsMargin(
    wordMeanings: List<Pair<String, String>>,
    hizbNumber: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val textColor = if (isDark) Color(0xFFD5E1DC) else Color(0xFF282620)
    val subColor = if (isDark) Color(0xFF9EB3AC) else Color(0xFF4F4A3E)

    Column(
        modifier = modifier.padding(top = 6.dp, bottom = 6.dp, start = 4.dp, end = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "معاني الكلمات",
            fontFamily = TajawalFontFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = MushafGreenBorder,
            textAlign = TextAlign.Center
        )
        HorizontalDivider(color = MushafGoldTrim.copy(alpha = 0.6f), thickness = 0.8.dp)

        if (wordMeanings.isEmpty()) {
            Text(
                text = "اضغط على أي آية لعرض المعاني والتفسير",
                fontFamily = TajawalFontFamily,
                fontSize = 8.sp,
                lineHeight = 12.sp,
                color = subColor,
                textAlign = TextAlign.Center
            )
        } else {
            wordMeanings.take(9).forEach { (term, meaning) ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "• $term",
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = meaning,
                        fontFamily = TajawalFontFamily,
                        fontSize = 7.8.sp,
                        lineHeight = 11.sp,
                        color = subColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        // Decorative Hizb marker badge in the margin matching printed Mushaf
        Box(
            modifier = Modifier
                .width(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, MushafGoldTrim, RoundedCornerShape(8.dp))
                .background(if (isDark) Color(0xFF172D24) else Color(0xFFEDE7D5))
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("حزب", fontSize = 7.sp, color = MushafGreenBorder, fontWeight = FontWeight.Bold)
                Text("$hizbNumber", fontSize = 10.sp, color = if (isDark) MushafGoldSoft else MushafGreenDeep, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Exact Dar Al-Maarifah color-coded Tajweed legend bar below the bottom green border,
 * plus the centered page number directly underneath.
 */
@Composable
fun TajweedLegendFooter(
    pageNumber: Int,
    isDark: Boolean,
    showLegend: Boolean = true,
    modifier: Modifier = Modifier
) {
    val barBg = if (isDark) Color(0xFF162922) else Color(0xFFE0E5DB)
    val labelColor = if (isDark) Color(0xFFD8E4DF) else Color(0xFF202522)

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (showLegend) {
            Surface(
                color = barBg,
                shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp),
                border = BorderStroke(0.8.dp, MushafGreenBorder.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendChip(TajweedRule.MADD_6.colorFor(isDark), "مد مشبع 6 حركات", labelColor)
                        LegendChip(TajweedRule.MADD_2.colorFor(isDark), "مد حركتين", labelColor)
                        LegendChip(TajweedRule.GHUNNAH_IKHFA.colorFor(isDark), "إخفاء وغنة (حركتين)", labelColor)
                        LegendChip(TajweedRule.TAFKHEEM.colorFor(isDark), "تفخيم", labelColor)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendChip(TajweedRule.MADD_2_4_6.colorFor(isDark), "مد 2 أو 4 أو 6 جوازاً", labelColor)
                        LegendChip(TajweedRule.IDGHAM_SILENT.colorFor(isDark), "إدغام، وما لا يُلفظ", labelColor)
                        LegendChip(TajweedRule.QALQALAH.colorFor(isDark), "قلقلة", labelColor)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "$pageNumber",
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = if (isDark) MushafGoldSoft else Color(0xFF1F2421)
        )
    }
}

@Composable
private fun LegendChip(dotColor: Color, label: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            fontFamily = TajawalFontFamily,
            fontSize = 7.4.sp,
            lineHeight = 9.sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
