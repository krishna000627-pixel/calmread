package com.calmread.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmread.app.ui.theme.EditorialSerif
import com.calmread.app.ui.theme.LocalCalmReadExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRelativeTime(timestampMs: Long): String {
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
fun calmCardBorder(): BorderStroke? {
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

@Composable
fun EditorialThumb(
    sourceName: String,
    paletteHex: Long,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp
) {
    val extras = LocalCalmReadExtras.current
    val base = if (extras.isEInk) Color(0xFFF3F3F3) else Color(paletteHex)
    val monogram = sourceName.split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifBlank { "CR" }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                if (extras.isEInk) {
                    Modifier
                        .background(Color.White)
                        .border(1.dp, Color.Black, RoundedCornerShape(cornerRadius))
                } else {
                    Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(base, base.copy(alpha = 0.72f))
                        )
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = monogram,
            fontFamily = EditorialSerif,
            fontSize = (minOf(width.value, height.value) * 0.34f).sp,
            fontWeight = FontWeight.SemiBold,
            color = if (extras.isEInk) Color.Black else Color.White.copy(alpha = 0.9f),
            letterSpacing = 1.sp
        )
    }
}
