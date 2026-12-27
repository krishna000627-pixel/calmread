package com.calmread.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.calmread.app.ui.theme.LocalCalmReadExtras

/**
 * Hushread-inspired swipe interaction:
 * - Swipe LEFT  -> reveals Quick Take summary sheet (never removes the article!)
 * - Swipe RIGHT -> toggles Save / Bookmark for quiet reading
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
    val haptic = LocalHapticFeedback.current
    val extras = LocalCalmReadExtras.current

    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.EndToStart -> {
                    haptics?.tick() ?: haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwipeQuickTake()
                    false
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptics?.confirm() ?: haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwipeToggleSave()
                    false
                }
                SwipeToDismissBoxValue.Settled -> true
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.28f }
    )

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        backgroundContent = {
            val dir = swipeState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when {
                    extras.isEInk -> Color(0xFFEBEBEB)
                    dir == SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.primaryContainer
                    dir == SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.surfaceVariant
                    else -> Color.Transparent
                },
                label = "swipe_bg"
            )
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
                when (dir) {
                    SwipeToDismissBoxValue.EndToStart -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Quick Take",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (extras.isEInk) Color.Black else MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Quick Take",
                                modifier = Modifier.size(18.dp),
                                tint = if (extras.isEInk) Color.Black else MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    SwipeToDismissBoxValue.StartToEnd -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Save",
                                modifier = Modifier.size(18.dp),
                                tint = if (extras.isEInk) Color.Black else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isSaved) "Remove Save" else "Save",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (extras.isEInk) Color.Black else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    else -> Unit
                }
            }
        }
    ) {
        content()
    }
}
