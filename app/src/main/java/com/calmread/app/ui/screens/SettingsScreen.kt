package com.calmread.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.calmread.app.domain.model.FeedLayout
import com.calmread.app.domain.model.ReaderFont
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.domain.model.SortRule
import com.calmread.app.domain.model.StartScreen
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import com.calmread.app.ui.components.CalmDivider
import com.calmread.app.ui.components.calmCardBorder

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    onStartScreenChange: (StartScreen) -> Unit,
    onLayoutChange: (FeedLayout) -> Unit,
    onSortChange: (SortRule) -> Unit,
    onThemeChange: (ReaderThemeMode) -> Unit,
    onFontChange: (ReaderFont) -> Unit,
    onTranslationDirChange: (TranslationDirection) -> Unit,
    onQuickTakeHintChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "CalmRead · Anti-algorithm, distraction-free",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "appearance") {
            SettingsCard(title = "THEME & E-INK MODE") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.readerTheme == mode,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        item(key = "feed_prefs") {
            SettingsCard(title = "FEED DEFAULTS") {
                Text("Start Screen", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StartScreen.entries.forEach { screen ->
                        FilterChip(
                            selected = prefs.startScreen == screen,
                            onClick = { onStartScreenChange(screen) },
                            label = { Text(screen.label) }
                        )
                    }
                }

                CalmDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text("Default Layout", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = prefs.feedLayout == layout,
                            onClick = { onLayoutChange(layout) },
                            label = { Text(layout.label) }
                        )
                    }
                }

                CalmDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text("Sorting Rule", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SortRule.entries.forEach { rule ->
                        FilterChip(
                            selected = prefs.sortRule == rule,
                            onClick = { onSortChange(rule) },
                            label = { Text(rule.label) }
                        )
                    }
                }
            }
        }

        item(key = "reader_prefs") {
            SettingsCard(title = "READER & BILINGUAL TRANSLATION") {
                Text("Default Typeface", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReaderFont.entries.forEach { font ->
                        FilterChip(
                            selected = prefs.readerFont == font,
                            onClick = { onFontChange(font) },
                            label = { Text(font.label) }
                        )
                    }
                }

                CalmDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text("Tap-to-Reveal Direction", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TranslationDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = prefs.translationDirection == dir,
                            onClick = { onTranslationDirChange(dir) },
                            label = { Text(dir.label) }
                        )
                    }
                }

                CalmDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onQuickTakeHintChange(!prefs.showQuickTakeHints) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show swipe gesture hints", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Subtle reminder for left-swipe Quick Take & right-swipe Save",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.showQuickTakeHints,
                        onCheckedChange = onQuickTakeHintChange
                    )
                }
            }
        }

        item(key = "about") {
            SettingsCard(title = "ABOUT CALMREAD") {
                Text(
                    text = "CalmRead organizes RSS & Atom feeds into chronological Story Timelines, strips web clutter for serene reading, supports inline English ↔ Hindi paragraph translation, and exports clean EPUBs for Kindle & E-Ink devices.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = calmCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}
