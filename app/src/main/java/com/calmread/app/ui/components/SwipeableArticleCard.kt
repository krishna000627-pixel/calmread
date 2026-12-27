package com.calmread.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calmread.app.ui.theme.LocalCalmReadExtras
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SWIPE_TRIGGER_FRACTION = 0.28f

/**
 * Hushread-inspired swipe interaction with live percentage indicator (0% -> 100%):
 * - Swipe LEFT  -> reveals Quick Take summary sheet (never dismisses the article!)
 * - Swipe RIGHT -> toggles Save / Bookmark for calm reading
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableArticleContainer(
    isSaved: Boolean,
    onSwipeQuickTake: () -> Unit,
    onSwipeToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptics = LocalCalmHaptics.current
    val fallbackHaptic = LocalHapticFeedback.current
    val extras = LocalCalmReadExtras.current

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.EndToStart -> {
                    haptics?.tick() ?: fallbackHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwipeQuickTake()
                    false
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptics?.confirm() ?: fallbackHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwipeToggleSave()
                    false
                }
                SwipeToDismissBoxValue.Settled -> true
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * SWIPE_TRIGGER_FRACTION }
    )

    var cardWidthPx by remember { mutableFloatStateOf(0f) }

    // Exact pixel-based swipe percentage scaled to activation threshold (0% -> 100%)
    val rawOffset = runCatching { abs(swipeState.requireOffset()) }.getOrDefault(0f)
    val triggerPx = (cardWidthPx * SWIPE_TRIGGER_FRACTION).coerceAtLeast(1f)
    val rawProgress = if (swipeState.dismissDirection == SwipeToDismissBoxValue.Settled || cardWidthPx <= 0f) {
        0f
    } else {
        (rawOffset / triggerPx).coerceIn(0f, 1f)
    }
    val pct = (rawProgress * 100f).roundToInt()
    val armed = pct >= 100

    var wasArmed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) {
        if (armed && !wasArmed) {
            haptics?.tick() ?: fallbackHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasArmed = armed
    }

    val badgeScale by animateFloatAsState(
        targetValue = if (armed) 1.07f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swipe_badge_scale"
    )

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier.onSizeChanged { cardWidthPx = it.width.toFloat() },
        backgroundContent = {
            val dir = swipeState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when {
                    extras.isEInk -> if (armed) Color(0xFFDCDCDC) else Color(0xFFF3F3F3)
                    dir == SwipeToDismissBoxValue.EndToStart -> {
                        if (armed) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    }
                    dir == SwipeToDismissBoxValue.StartToEnd -> {
                        if (armed) MaterialTheme.colorScheme.surfaceVariant
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    }
                    else -> Color.Transparent
                },
                label = "swipe_bg"
            )
            val fgColor = when {
                extras.isEInk -> Color.Black
                dir == SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
            val alignment = when (dir) {
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                if (dir == SwipeToDismissBoxValue.EndToStart || dir == SwipeToDismissBoxValue.StartToEnd) {
                    val isQuickTake = dir == SwipeToDismissBoxValue.EndToStart
                    val label = if (isQuickTake) "Quick Take" else if (isSaved) "Remove Save" else "Save"
                    Column(
                        modifier = Modifier.scale(badgeScale),
                        horizontalAlignment = if (isQuickTake) Alignment.End else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isQuickTake) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Save",
                                    modifier = Modifier.size(18.dp),
                                    tint = fgColor
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (armed) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = fgColor
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (armed) {
                                    if (extras.isEInk) Color.Black else fgColor
                                } else {
                                    fgColor.copy(alpha = 0.14f)
                                },
                                border = if (extras.isEInk) BorderStroke(1.dp, Color.Black) else null
                            ) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (armed) {
                                        if (extras.isEInk) Color.White else MaterialTheme.colorScheme.surface
                                    } else {
                                        fgColor
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (isQuickTake) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "Quick Take",
                                    modifier = Modifier.size(18.dp),
                                    tint = fgColor
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { rawProgress },
                            modifier = Modifier
                                .width(110.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = fgColor,
                            trackColor = fgColor.copy(alpha = 0.2f)
                        )
                    }
                }
            }
        }
    ) {
        content()
    }
}
