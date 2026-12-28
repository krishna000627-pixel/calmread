package com.calmread.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.calmread.app.ui.theme.EditorialSerif
import com.calmread.app.ui.theme.LocalCalmReadExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRelativeTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Never synced"
    val diff = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diff / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 2 -> "Just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.ENGLISH).format(Date(timestampMs))
    }
}

fun formatTimelineDate(timestampMs: Long): String =
    SimpleDateFormat("EEE, MMM d · h:mm a", Locale.ENGLISH).format(Date(timestampMs))

fun formatEditionDate(): String =
    SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(Date())

/**
 * Strips raw Hacker News RSS boilerplate ("Article URL: ... Comments URL: ... Points: ...")
 * so cards, timelines, and reader previews always show calm readable metadata.
 */
fun formatCleanSubtitle(raw: String): String {
    if (!raw.contains("Article URL:", ignoreCase = true) &&
        !raw.contains("Comments URL:", ignoreCase = true)
    ) return raw

    val url = Regex("https?://\\S+").find(raw)?.value
    val host = url?.let { runCatching { java.net.URI(it).host?.removePrefix("www.") }.getOrNull() }
    val pts = Regex("Points:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.getOrNull(1)
    val cmts = Regex("Comments:\\s*(\\d+)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.getOrNull(1)
    return listOfNotNull(
        host,
        pts?.let { "$it pts" },
        cmts?.let { "$it comments" }
    ).joinToString(" · ").ifBlank { "Community research link" }
}

@Composable
fun CalmDivider(modifier: Modifier = Modifier) {
    val extras = LocalCalmReadExtras.current
    HorizontalDivider(
        modifier = modifier,
        thickness = if (extras.isEInk) 1.dp else 0.75.dp,
        color = extras.hairline
    )
}

@Composable
fun calmCardBorder(): BorderStroke {
    val extras = LocalCalmReadExtras.current
    return if (extras.isEInk) BorderStroke(1.dp, Color.Black)
    else BorderStroke(0.75.dp, extras.hairline)
}

@Composable
fun TagPill(
    label: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val extras = LocalCalmReadExtras.current
    val bg = when {
        extras.isEInk && emphasized -> Color.Black
        extras.isEInk -> Color.White
        emphasized -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        extras.isEInk && emphasized -> Color.White
        extras.isEInk -> Color.Black
        emphasized -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = if (extras.isEInk) BorderStroke(1.dp, Color.Black) else null

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = border
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.4.sp
            ),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun SourceBadge(
    sourceName: String,
    accentHex: Long,
    modifier: Modifier = Modifier
) {
    val extras = LocalCalmReadExtras.current
    val dotColor = if (extras.isEInk) Color.Black else Color(accentHex)
    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(dotColor)
    )
}

/**
 * Displays real RSS cover photography via Coil 3 (automatically grayscale in E-Ink mode),
 * falling back cleanly to a calm editorial monogram tile when no image is provided.
 */
@Composable
fun ArticleCoverImage(
    imageUrl: String?,
    sourceName: String,
    paletteHex: Long,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val extras = LocalCalmReadExtras.current
    val shape = RoundedCornerShape(cornerRadius)
    val grayscaleFilter = if (extras.isEInk) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    } else null

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(shape)
            .then(if (extras.isEInk) Modifier.border(1.dp, Color.Black, shape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        MonogramTile(sourceName, paletteHex, width, height)
        if (!imageUrl.isNullOrBlank()) {
            val context = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(if (extras.isEInk) 0 else 160)
                    .build(),
                contentDescription = sourceName,
                contentScale = ContentScale.Crop,
                colorFilter = grayscaleFilter,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun MonogramTile(
    sourceName: String,
    paletteHex: Long,
    width: Dp,
    height: Dp
) {
    val extras = LocalCalmReadExtras.current
    val base = if (extras.isEInk) Color(0xFFF3F3F3) else Color(paletteHex)
    val monogram = buildSourceMonogram(sourceName)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (extras.isEInk) Brush.linearGradient(listOf(Color.White, Color(0xFFEDEDED)))
                else Brush.linearGradient(listOf(base, base.copy(alpha = 0.76f)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = monogram,
            fontFamily = EditorialSerif,
            fontSize = (minOf(width.value, height.value) * 0.34f).sp,
            fontWeight = FontWeight.SemiBold,
            color = if (extras.isEInk) Color.Black else Color.White.copy(alpha = 0.92f),
            letterSpacing = 1.sp
        )
    }
}

/**
 * Generates clean 2-letter editorial monograms from feed names without ever picking
 * punctuation such as '(' or '.'.
 * Examples:
 * - "ScienceDaily (Top Science)" -> "SD"
 * - "TechCrunch" -> "TC"
 * - "Phys.org" -> "PO"
 * - "arXiv CS.AI" -> "AX"
 * - "MIT News (Research)" -> "MN"
 */
fun buildSourceMonogram(sourceName: String): String {
    val trimmed = sourceName.trim()
    if (trimmed.isBlank()) return "CR"

    val lower = trimmed.lowercase(Locale.ROOT)
    when {
        lower.startsWith("arxiv") -> return "AX"
        lower.startsWith("bbc") -> return "BB"
        lower.startsWith("npr") -> return "NP"
        lower.startsWith("mit") -> return "MT"
        lower.startsWith("phys") -> return "PO"
        lower.startsWith("sciencedaily") -> return "SD"
        lower.startsWith("techcrunch") -> return "TC"
        lower.startsWith("hacker news") -> return "HN"
        lower.startsWith("ars technica") -> return "AT"
        lower.startsWith("quanta") -> return "QM"
        lower.startsWith("the verge") -> return "TV"
        lower.startsWith("the conversation") -> return "TC"
        lower.startsWith("bytebytego") -> return "BG"
        lower.startsWith("one useful thing") -> return "OU"
        lower.startsWith("experimental history") -> return "EH"
        lower.startsWith("farnam") -> return "FS"
        lower.startsWith("aeon") -> return "AE"
        lower.startsWith("benedict") -> return "BE"
        lower.startsWith("the diff") -> return "TD"
        lower.startsWith("noema") -> return "NM"
    }

    // Strip parenthetical suffixes like "(Top Science)" or "(Business)"
    val cleaned = trimmed.replace(Regex("\\([^)]*\\)"), " ").trim()
    val words = cleaned.split(Regex("[\\s._\\-/]+"))
        .map { w -> w.filter { it.isLetterOrDigit() } }
        .filter { it.isNotBlank() && it.lowercase(Locale.ROOT) !in setOf("the", "and", "of", "for", "news") }

    if (words.size >= 2) {
        return "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
    }

    val single = words.firstOrNull() ?: cleaned.filter { it.isLetterOrDigit() }
    if (single.isBlank()) return "CR"

    // CamelCase check (e.g., "TechCrunch" -> "TC", "ScienceDaily" -> "SD")
    val upperChars = single.filterIndexed { idx, ch -> idx == 0 || ch.isUpperCase() }
    if (upperChars.length >= 2) return upperChars.take(2).uppercase(Locale.ROOT)

    return single.take(2).uppercase(Locale.ROOT)
}
