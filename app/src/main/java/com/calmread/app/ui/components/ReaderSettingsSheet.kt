package com.calmread.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calmread.app.domain.model.ReaderFont
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import com.calmread.app.ui.theme.EInkBackground
import com.calmread.app.ui.theme.NightBackground
import com.calmread.app.ui.theme.PaperBackground
import com.calmread.app.ui.theme.SepiaBackground
import com.calmread.app.ui.theme.toFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(
    prefs: UserPreferences,
    onDismiss: () -> Unit,
    onThemeChange: (ReaderThemeMode) -> Unit,
    onFontChange: (ReaderFont) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onMarginChange: (Float) -> Unit,
    onTranslationDirChange: (TranslationDirection) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Reading Canvas",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Theme swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "THEME",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        ReaderThemeMode.LIGHT to PaperBackground,
                        ReaderThemeMode.SEPIA to SepiaBackground,
                        ReaderThemeMode.DARK to NightBackground,
                        ReaderThemeMode.E_INK to EInkBackground
                    )
                    modes.forEach { (mode, swatch) ->
                        val selected = prefs.readerTheme == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onThemeChange(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = swatch,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else Color.Gray.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Aa",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (mode == ReaderThemeMode.DARK) Color(0xFFECEAE4) else Color(0xFF1A1A1A)
                                )
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (mode == ReaderThemeMode.DARK) Color(0xFFAEB4BC) else Color(0xFF3C3C3C)
                                )
                            }
                        }
                    }
                }
            }

            // Typeface selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TYPEFACE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReaderFont.entries.forEach { font ->
                        val selected = prefs.readerFont == font
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onFontChange(font) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (font) {
                                        ReaderFont.SERIF -> "Serif"
                                        ReaderFont.SANS -> "Sans"
                                        ReaderFont.MONO -> "Mono"
                                    },
                                    fontFamily = font.toFontFamily(),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Font Size / Line Height / Margins
            SliderRow(
                label = "Text Size",
                valueLabel = "${prefs.fontSizeSp.toInt()} sp",
                value = prefs.fontSizeSp,
                range = 14f..26f,
                onValueChange = onFontSizeChange
            )

            SliderRow(
                label = "Line Spacing",
                valueLabel = String.format("%.2f×", prefs.lineHeightMultiplier),
                value = prefs.lineHeightMultiplier,
                range = 1.35f..2.0f,
                onValueChange = onLineHeightChange
            )

            SliderRow(
                label = "Side Margins",
                valueLabel = "${prefs.marginHorizontalDp.toInt()} dp",
                value = prefs.marginHorizontalDp,
                range = 12f..36f,
                onValueChange = onMarginChange
            )

            // Translation Direction
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "INLINE TAP-TO-TRANSLATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TranslationDirection.entries.forEach { dir ->
                        val selected = prefs.translationDirection == dir
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onTranslationDirChange(dir) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dir.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
