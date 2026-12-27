package com.calmread.app.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.viewmodel.FeedbackToast
import com.calmread.app.ui.viewmodel.FeedbackTone
import kotlinx.coroutines.delay

/**
 * High-quality tactile feedback dispatcher across CalmRead.
 * Respects the user's "Haptic feedback" toggle in Settings and uses platform-native
 * Android tactile primitives (light ticks for switches/taps, confirm/reject for actions).
 */
class CalmHaptics(
    private val view: View,
    private val enabled: Boolean
) {
    fun tick() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun tap() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun confirm() {
        if (!enabled) return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        }
    }

    fun longPress() {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun reject() {
        if (!enabled) return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}

val LocalCalmHaptics = staticCompositionLocalOf<CalmHaptics?> { null }

@Composable
fun rememberCalmHaptics(enabled: Boolean): CalmHaptics {
    val view = LocalView.current
    return remember(view, enabled) { CalmHaptics(view, enabled) }
}

/**
 * Calm floating feedback capsule that replaces clunky default snackbars.
 */
@Composable
fun CalmFeedbackBanner(
    toast: FeedbackToast?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = LocalCalmReadExtras.current
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(2600L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut(),
        modifier = modifier
    ) {
        toast?.let { t ->
            val icon = when (t.tone) {
                FeedbackTone.SUCCESS -> Icons.Outlined.CheckCircle
                FeedbackTone.ERROR -> Icons.Outlined.ErrorOutline
                FeedbackTone.INFO -> Icons.Outlined.Info
            }
            val accent = when {
                extras.isEInk -> Color.Black
                t.tone == FeedbackTone.SUCCESS -> MaterialTheme.colorScheme.primary
                t.tone == FeedbackTone.ERROR -> Color(0xFFB33A3A)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (extras.isEInk) 1.2.dp else 0.9.dp,
                    color = if (extras.isEInk) Color.Black else accent.copy(alpha = 0.35f)
                ),
                shadowElevation = if (extras.isEInk) 0.dp else 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = accent
                    )
                    Text(
                        text = t.message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
