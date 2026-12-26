package com.islamencyclopedia.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.islamencyclopedia.app.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

fun copyText(context: Context, label: String, text: String, toastMessage: String = "تم النسخ إلى الحافظة") {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

fun shareText(context: Context, text: String, title: String = "موسوعة الإسلام الشاملة") {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

/** Subtle repeating Islamic 8-pointed star geometric pattern backdrop */
@Composable
fun IslamicGeometricBackground(
    modifier: Modifier = Modifier,
    lineColor: Color = GoldLight.copy(alpha = 0.14f)
) {
    Canvas(modifier = modifier) {
        val step = 92f
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val r = step * 0.36f
        for (row in 0..rows) {
            for (col in 0..cols) {
                val cx = col * step + if (row % 2 == 1) step / 2f else 0f
                val cy = row * step
                val path = Path()
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val px = cx + r * cos(angle).toFloat()
                    val py = cy + r * sin(angle).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, lineColor, style = Stroke(width = 1.2f))
                rotate(22.5f, pivot = Offset(cx, cy)) {
                    drawRect(
                        color = lineColor,
                        topLeft = Offset(cx - r * 0.55f, cy - r * 0.55f),
                        size = androidx.compose.ui.geometry.Size(r * 1.1f, r * 1.1f),
                        style = Stroke(width = 0.9f)
                    )
                }
            }
        }
    }
}

/** Ornate Rub el Hizb emblem used as app logo */
@Composable
fun IslamicStarEmblem(size: Dp = 44.dp, tint: Color = GoldLight) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val side = w * 0.58f
            drawRect(
                color = tint,
                topLeft = Offset(cx - side / 2f, cy - side / 2f),
                size = androidx.compose.ui.geometry.Size(side, side),
                style = Stroke(width = w * 0.05f)
            )
            rotate(45f, pivot = Offset(cx, cy)) {
                drawRect(
                    color = tint,
                    topLeft = Offset(cx - side / 2f, cy - side / 2f),
                    size = androidx.compose.ui.geometry.Size(side, side),
                    style = Stroke(width = w * 0.05f)
                )
            }
            drawCircle(color = tint.copy(alpha = 0.25f), radius = w * 0.16f)
            drawCircle(color = tint, radius = w * 0.07f)
        }
    }
}

/** Decorative Ayah number medallion */
@Composable
fun AyahNumberBadge(number: Int, modifier: Modifier = Modifier) {
    Box(modifier = modifier.size(34.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val s = size.width * 0.60f
            drawRect(
                color = GoldAccent,
                topLeft = Offset(c.x - s / 2f, c.y - s / 2f),
                size = androidx.compose.ui.geometry.Size(s, s),
                style = Stroke(width = 1.6f)
            )
            rotate(45f, pivot = c) {
                drawRect(
                    color = GoldAccent,
                    topLeft = Offset(c.x - s / 2f, c.y - s / 2f),
                    size = androidx.compose.ui.geometry.Size(s, s),
                    style = Stroke(width = 1.6f)
                )
            }
        }
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Ornate Surah Header Banner */
@Composable
fun SurahHeaderBanner(nameArabic: String, revelationType: String, ayahCount: Int, showBismillah: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldPrimary, EmeraldDeep))
                )
                .padding(vertical = 14.dp, horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            IslamicGeometricBackground(
                modifier = Modifier.matchParentSize(),
                lineColor = GoldLight.copy(alpha = 0.14f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = GoldLight.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = revelationType,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight
                    )
                }
                Text(
                    text = nameArabic,
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Color.White
                )
                Surface(
                    color = GoldLight.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "$ayahCount آية",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight
                    )
                }
            }
        }
        if (showBismillah) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                fontFamily = AmiriFontFamily,
                fontSize = 26.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                modifier = Modifier.width(160.dp),
                thickness = 1.dp,
                color = GoldAccent.copy(alpha = 0.5f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncyclopediaTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = GoldLight
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = EmeraldPrimary,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}

@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            content = content
        )
    }
}

@Composable
fun SourceBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = "المصدر: $text",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ActionIconRow(
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onBookmark: (() -> Unit)? = null,
    isBookmarked: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Share, contentDescription = "مشاركة", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
        if (onBookmark != null) {
            IconButton(onClick = onBookmark, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = "حفظ",
                    modifier = Modifier.size(18.dp),
                    tint = if (isBookmarked) GoldAccent else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SectionTile(
    title: String,
    icon: ImageVector,
    accent: Color = EmeraldPrimary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LuxuryCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
