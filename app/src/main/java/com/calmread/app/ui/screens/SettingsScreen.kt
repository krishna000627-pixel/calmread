package com.calmread.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmread.app.domain.model.FeedLayout
import com.calmread.app.domain.model.ReaderFont
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.domain.model.SortRule
import com.calmread.app.domain.model.StartScreen
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.LocalCalmHaptics
import com.calmread.app.ui.components.calmCardBorder
import com.calmread.app.ui.theme.EInkBackground
import com.calmread.app.ui.theme.EditorialSerif
import com.calmread.app.ui.theme.LocalCalmReadExtras
import com.calmread.app.ui.theme.NightBackground
import com.calmread.app.ui.theme.PaperBackground
import com.calmread.app.ui.theme.SepiaBackground
import com.calmread.app.ui.theme.calmSwitchColors

private enum class PickerDialog {
    START_SCREEN, LAYOUT, SORT, FONT, TRANSLATION_DIR, PRUNE_DAYS
}

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    activeFeedCount: Int,
    totalFeedCount: Int,
    onOpenManageFeeds: () -> Unit,
    onStartScreenChange: (StartScreen) -> Unit,
    onLayoutChange: (FeedLayout) -> Unit,
    onSortChange: (SortRule) -> Unit,
    onThemeChange: (ReaderThemeMode) -> Unit,
    onFontChange: (ReaderFont) -> Unit,
    onTapTranslateChange: (Boolean) -> Unit,
    onTranslationDirChange: (TranslationDirection) -> Unit,
    onQuickTakeHintChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onPruneDaysChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalCalmHaptics.current
    val extras = LocalCalmReadExtras.current
    var activePicker by remember { mutableStateOf<PickerDialog?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Personalize your reading desk, sources & feedback",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Visual Theme Swatches
        item(key = "theme_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("APPEARANCE & E-INK")
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = calmCardBorder()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val cards = listOf(
                                Triple(ReaderThemeMode.LIGHT, PaperBackground, Color(0xFF1D2125)),
                                Triple(ReaderThemeMode.SEPIA, SepiaBackground, Color(0xFF2E241C)),
                                Triple(ReaderThemeMode.DARK, NightBackground, Color(0xFFECEAE4)),
                                Triple(ReaderThemeMode.E_INK, EInkBackground, Color.Black)
                            )
                            cards.forEach { (mode, bg, ink) ->
                                val selected = prefs.readerTheme == mode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics?.tick()
                                            onThemeChange(mode)
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else Color.Gray.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Aa",
                                            fontFamily = EditorialSerif,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ink
                                        )
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ink.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics?.tick()
                                    onThemeChange(
                                        if (prefs.readerTheme == ReaderThemeMode.SYSTEM) ReaderThemeMode.LIGHT
                                        else ReaderThemeMode.SYSTEM
                                    )
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Match system appearance",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "Switches automatically between Paper & Night",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.readerTheme == ReaderThemeMode.SYSTEM,
                                onCheckedChange = { useSystem ->
                                    haptics?.tick()
                                    onThemeChange(if (useSystem) ReaderThemeMode.SYSTEM else ReaderThemeMode.LIGHT)
                                },
                                colors = calmSwitchColors()
                            )
                        }
                    }
                }
            }
        }

        // Content & RSS Sub-Page Highlight
        item(key = "rss_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("CONTENT & SOURCES")
                SettingsGroupSurface {
                    SettingsNavRow(
                        icon = Icons.Outlined.RssFeed,
                        iconBg = Color(0xFF2D5A4C),
                        title = "Manage RSS Feeds",
                        subtitle = "$activeFeedCount of $totalFeedCount feeds active · Business, Tech & Research",
                        badgeText = "$activeFeedCount/$totalFeedCount",
                        onClick = {
                            haptics?.tap()
                            onOpenManageFeeds()
                        }
                    )
                    CalmDivider(modifier = Modifier.padding(start = 60.dp))
                    SettingsNavRow(
                        icon = Icons.Outlined.Home,
                        iconBg = Color(0xFF2F5575),
                        title = "Start Screen",
                        subtitle = prefs.startScreen.label,
                        onClick = {
                            haptics?.tick()
                            activePicker = PickerDialog.START_SCREEN
                        }
                    )
                    CalmDivider(modifier = Modifier.padding(start = 60.dp))
                    SettingsNavRow(
                        icon = Icons.Outlined.ViewAgenda,
                        iconBg = Color(0xFF5C6B4E),
                        title = "Default Feed Layout",
                        subtitle = "${prefs.feedLayout.label} view",
                        onClick = {
                            haptics?.tick()
                            activePicker = PickerDialog.LAYOUT
                        }
                    )
                    CalmDivider(modifier = Modifier.padding(start = 60.dp))
                    SettingsNavRow(
                        icon = Icons.Outlined.SwapVert,
                        iconBg = Color(0xFF6B4F43),
                        title = "Sorting Rule",
                        subtitle = prefs.sortRule.label,
                        onClick = {
                            haptics?.tick()
                            activePicker = PickerDialog.SORT
                        }
                    )
                }
            }
        }

        // Reading, Translation & Feedback
        item(key = "reader_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("READING, TRANSLATION & FEEDBACK")
                SettingsGroupSurface {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Translate,
                        iconBg = Color(0xFF6D4C6B),
                        title = "Tap paragraph for Hindi",
                        subtitle = if (prefs.tapToTranslateEnabled) "ON · Tap any line while reading" else "OFF · Plain reading only",
                        checked = prefs.tapToTranslateEnabled,
                        onCheckedChange = {
                            haptics?.tick()
                            onTapTranslateChange(it)
                        }
                    )
                    if (prefs.tapToTranslateEnabled) {
                        CalmDivider(modifier = Modifier.padding(start = 60.dp))
                        SettingsNavRow(
                            icon = Icons.Outlined.Translate,
                            iconBg = Color(0xFF7A5A78),
                            title = "Translation Direction",
                            subtitle = prefs.translationDirection.label,
                            onClick = {
                                haptics?.tick()
                                activePicker = PickerDialog.TRANSLATION_DIR
                            }
                        )
                    }
                    CalmDivider(modifier = Modifier.padding(start = 60.dp))
                    SettingsNavRow(
                        icon = Icons.Outlined.TextFields,
                        iconBg = Color(0xFF4A5568),
                        title = "Default Typeface",
                        subtitle = "${prefs.readerFont.label} · ${prefs.fontSizeSp.toInt()}sp",
                        onClick = {
                            haptics?.tick()
                            activePicker = PickerDialog.FONT
                        }
                    )
                    CalmDivider(modifier = Modifier.padding(start = 60.dp))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        iconBg = Color(0xFF8A4B2A),
                        title = "Tactile haptic feedback",
                        subtitle = "Crisp ticks on switches, swipes & highlights",
                        checked = prefs.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onHapticsChange(enabled)
                            if (enabled) haptics?.confirm()
                        }
                    )
                    CalmDivider(modifier = Modifier.padding(start = 60.dp))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.AutoAwesome,
                        iconBg = Color(0xFF3B6064),
                        title = "Show subtle gesture hints",
                        subtitle = "Swipe & tap guidance in feed and reader",
                        checked = prefs.showQuickTakeHints,
                        onCheckedChange = {
                            haptics?.tick()
                            onQuickTakeHintChange(it)
                        }
                    )
                }
            }
        }

        // Storage & About
        item(key = "storage_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("STORAGE & ABOUT")
                SettingsGroupSurface {
                    SettingsNavRow(
                        icon = Icons.Outlined.CleaningServices,
                        iconBg = Color(0xFF52606D),
                        title = "Keep unread stories for",
                        subtitle = "${prefs.autoPruneDays} days (Saved & Highlights never expire)",
                        onClick = {
                            haptics?.tick()
                            activePicker = PickerDialog.PRUNE_DAYS
                        }
                    )
                    CalmDivider(modifier = Modifier.padding(start = 60.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Outlined.Info, Color(0xFF2D5A4C), extras.isEInk)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("CalmRead v1.1.0", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Free, non-paywalled Business, Tech & open-access research summaries with E-Ink mode and EPUB export.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Option Picker Dialogs
    when (activePicker) {
        PickerDialog.START_SCREEN -> RadioPickerDialog(
            title = "Start Screen",
            options = StartScreen.entries.map { it.label to (prefs.startScreen == it) },
            onSelect = { idx ->
                haptics?.tick()
                onStartScreenChange(StartScreen.entries[idx])
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )

        PickerDialog.LAYOUT -> RadioPickerDialog(
            title = "Default Feed Layout",
            options = FeedLayout.entries.map { it.label to (prefs.feedLayout == it) },
            onSelect = { idx ->
                haptics?.tick()
                onLayoutChange(FeedLayout.entries[idx])
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )

        PickerDialog.SORT -> RadioPickerDialog(
            title = "Sorting Rule",
            options = SortRule.entries.map { it.label to (prefs.sortRule == it) },
            onSelect = { idx ->
                haptics?.tick()
                onSortChange(SortRule.entries[idx])
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )

        PickerDialog.FONT -> RadioPickerDialog(
            title = "Default Typeface",
            options = ReaderFont.entries.map { it.label to (prefs.readerFont == it) },
            onSelect = { idx ->
                haptics?.tick()
                onFontChange(ReaderFont.entries[idx])
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )

        PickerDialog.TRANSLATION_DIR -> RadioPickerDialog(
            title = "Translation Direction",
            options = TranslationDirection.entries.map { it.label to (prefs.translationDirection == it) },
            onSelect = { idx ->
                haptics?.tick()
                onTranslationDirChange(TranslationDirection.entries[idx])
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )

        PickerDialog.PRUNE_DAYS -> {
            val choices = listOf(7, 14, 30, 60)
            RadioPickerDialog(
                title = "Keep unread stories for",
                options = choices.map { "$it days" to (prefs.autoPruneDays == it) },
                onSelect = { idx ->
                    haptics?.tick()
                    onPruneDaysChange(choices[idx])
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        null -> Unit
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun SettingsGroupSurface(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = calmCardBorder()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, bgColor: Color, isEInk: Boolean) {
    val extras = LocalCalmReadExtras.current
    val containerColor = when {
        isEInk -> Color(0xFFEEEEEE)
        extras.isDark -> bgColor.copy(alpha = 0.28f)
        else -> bgColor.copy(alpha = 0.14f)
    }
    val iconTint = when {
        isEInk -> Color.Black
        extras.isDark -> lerp(bgColor, Color.White, 0.58f)
        else -> bgColor
    }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = iconTint
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val extras = LocalCalmReadExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, iconBg, extras.isEInk)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (badgeText != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(19.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val extras = LocalCalmReadExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, iconBg, extras.isEInk)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = calmSwitchColors()
        )
    }
}

@Composable
private fun RadioPickerDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { idx, (label, selected) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(idx) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(selected = selected, onClick = { onSelect(idx) })
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
