package com.calmread.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.calmread.app.domain.model.FeedLayout
import com.calmread.app.domain.model.ReaderFont
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.domain.model.SortRule
import com.calmread.app.domain.model.StartScreen
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.calmReadDataStore: DataStore<Preferences> by preferencesDataStore(name = "calmread_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        val FEED_LAYOUT = stringPreferencesKey("feed_layout")
        val SORT_RULE = stringPreferencesKey("sort_rule")
        val START_SCREEN = stringPreferencesKey("start_screen")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val READER_FONT = stringPreferencesKey("reader_font")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_HEIGHT = floatPreferencesKey("line_height_multiplier")
        val MARGIN_DP = floatPreferencesKey("margin_horizontal_dp")
        val TAP_TO_TRANSLATE = booleanPreferencesKey("tap_to_translate_enabled")
        val TRANSLATION_DIR = stringPreferencesKey("translation_direction")
        val SHOW_QUICK_TAKE_HINTS = booleanPreferencesKey("show_quick_take_hints")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUTO_PRUNE_DAYS = intPreferencesKey("auto_prune_days")
        val PINNED_FOLDER_ID = stringPreferencesKey("pinned_folder_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.calmReadDataStore.data.map { prefs ->
        UserPreferences(
            feedLayout = runCatching {
                FeedLayout.valueOf(prefs[Keys.FEED_LAYOUT] ?: FeedLayout.CARD.name)
            }.getOrDefault(FeedLayout.CARD),
            sortRule = runCatching {
                SortRule.valueOf(prefs[Keys.SORT_RULE] ?: SortRule.TIMELINE.name)
            }.getOrDefault(SortRule.TIMELINE),
            startScreen = runCatching {
                StartScreen.valueOf(prefs[Keys.START_SCREEN] ?: StartScreen.TODAY.name)
            }.getOrDefault(StartScreen.TODAY),
            readerTheme = runCatching {
                ReaderThemeMode.valueOf(prefs[Keys.READER_THEME] ?: ReaderThemeMode.LIGHT.name)
            }.getOrDefault(ReaderThemeMode.LIGHT),
            readerFont = runCatching {
                ReaderFont.valueOf(prefs[Keys.READER_FONT] ?: ReaderFont.SERIF.name)
            }.getOrDefault(ReaderFont.SERIF),
            fontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 18f,
            lineHeightMultiplier = prefs[Keys.LINE_HEIGHT] ?: 1.65f,
            marginHorizontalDp = prefs[Keys.MARGIN_DP] ?: 22f,
            tapToTranslateEnabled = prefs[Keys.TAP_TO_TRANSLATE] ?: true,
            translationDirection = runCatching {
                TranslationDirection.valueOf(
                    prefs[Keys.TRANSLATION_DIR] ?: TranslationDirection.EN_TO_HI.name
                )
            }.getOrDefault(TranslationDirection.EN_TO_HI),
            showQuickTakeHints = prefs[Keys.SHOW_QUICK_TAKE_HINTS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            autoPruneDays = prefs[Keys.AUTO_PRUNE_DAYS] ?: 14,
            pinnedFolderId = prefs[Keys.PINNED_FOLDER_ID]
        )
    }

    suspend fun setFeedLayout(layout: FeedLayout) {
        context.calmReadDataStore.edit { it[Keys.FEED_LAYOUT] = layout.name }
    }

    suspend fun setSortRule(rule: SortRule) {
        context.calmReadDataStore.edit { it[Keys.SORT_RULE] = rule.name }
    }

    suspend fun setStartScreen(screen: StartScreen) {
        context.calmReadDataStore.edit { it[Keys.START_SCREEN] = screen.name }
    }

    private val bootPrefs by lazy {
        context.getSharedPreferences("calmread_boot_theme", Context.MODE_PRIVATE)
    }

    /**
     * Synchronous theme lookup used on cold launch (frame 0) to eliminate any
     * white -> dark flash after force-stop or process restart.
     */
    fun getCachedThemeMode(): ReaderThemeMode {
        val raw = bootPrefs.getString("theme_mode", null) ?: return ReaderThemeMode.LIGHT
        return runCatching { ReaderThemeMode.valueOf(raw) }.getOrDefault(ReaderThemeMode.LIGHT)
    }

    fun cacheThemeModeSync(mode: ReaderThemeMode) {
        bootPrefs.edit().putString("theme_mode", mode.name).apply()
    }

    suspend fun setReaderTheme(mode: ReaderThemeMode) {
        cacheThemeModeSync(mode)
        context.calmReadDataStore.edit { it[Keys.READER_THEME] = mode.name }
    }

    suspend fun setReaderFont(font: ReaderFont) {
        context.calmReadDataStore.edit { it[Keys.READER_FONT] = font.name }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.calmReadDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(14f, 26f) }
    }

    suspend fun setLineHeight(multiplier: Float) {
        context.calmReadDataStore.edit { it[Keys.LINE_HEIGHT] = multiplier.coerceIn(1.35f, 2.0f) }
    }

    suspend fun setHorizontalMargin(marginDp: Float) {
        context.calmReadDataStore.edit { it[Keys.MARGIN_DP] = marginDp.coerceIn(12f, 36f) }
    }

    suspend fun setTapToTranslateEnabled(enabled: Boolean) {
        context.calmReadDataStore.edit { it[Keys.TAP_TO_TRANSLATE] = enabled }
    }

    suspend fun setTranslationDirection(direction: TranslationDirection) {
        context.calmReadDataStore.edit { it[Keys.TRANSLATION_DIR] = direction.name }
    }

    suspend fun setShowQuickTakeHints(show: Boolean) {
        context.calmReadDataStore.edit { it[Keys.SHOW_QUICK_TAKE_HINTS] = show }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.calmReadDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAutoPruneDays(days: Int) {
        context.calmReadDataStore.edit { it[Keys.AUTO_PRUNE_DAYS] = days.coerceIn(7, 90) }
    }

    suspend fun setPinnedFolderId(folderId: String?) {
        context.calmReadDataStore.edit {
            if (folderId == null) it.remove(Keys.PINNED_FOLDER_ID)
            else it[Keys.PINNED_FOLDER_ID] = folderId
        }
    }
}
