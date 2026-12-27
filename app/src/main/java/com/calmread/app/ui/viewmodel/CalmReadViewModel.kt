package com.calmread.app.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calmread.app.CalmReadApp
import com.calmread.app.data.export.EpubExporter
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.FeedItem
import com.calmread.app.domain.model.FeedLayout
import com.calmread.app.domain.model.FeedSource
import com.calmread.app.domain.model.Folder
import com.calmread.app.domain.model.Highlight
import com.calmread.app.domain.model.ReaderFont
import com.calmread.app.domain.model.ReaderThemeMode
import com.calmread.app.domain.model.SortRule
import com.calmread.app.domain.model.StartScreen
import com.calmread.app.domain.model.StoryCluster
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FeedFilterState(
    val folderId: String? = null,
    val tag: String? = null,
    val unreadOnly: Boolean = false,
    val papersOnly: Boolean = false,
    val todayOnly: Boolean = false,
    val query: String = ""
)

enum class FeedbackTone { INFO, SUCCESS, ERROR }

data class FeedbackToast(
    val message: String,
    val tone: FeedbackTone = FeedbackTone.INFO,
    val id: Long = System.nanoTime()
)

class CalmReadViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as CalmReadApp).repository

    val prefs: StateFlow<UserPreferences> = repository.prefsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserPreferences(readerTheme = repository.preferences.getCachedThemeMode())
    )

    val folders: StateFlow<List<Folder>> = repository.foldersFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val feeds: StateFlow<List<FeedSource>> = repository.feedsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val clusters: StateFlow<List<StoryCluster>> = repository.clustersFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val articles: StateFlow<List<Article>> = repository.articlesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val highlights: StateFlow<List<Highlight>> = repository.highlightsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    private val _filter = MutableStateFlow(FeedFilterState())
    val filter: StateFlow<FeedFilterState> = _filter.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _hasSyncedOnce = MutableStateFlow(false)
    val hasSyncedOnce: StateFlow<Boolean> = _hasSyncedOnce.asStateFlow()

    private val _feedback = MutableSharedFlow<FeedbackToast>(extraBufferCapacity = 6)
    val feedback: SharedFlow<FeedbackToast> = _feedback.asSharedFlow()

    private val _quickTakeArticle = MutableStateFlow<Article?>(null)
    val quickTakeArticle: StateFlow<Article?> = _quickTakeArticle.asStateFlow()

    val availableTags: StateFlow<List<String>> = articles.combine(clusters) { artList, _ ->
        artList.flatMap { it.tags }.distinct().sorted().take(12)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedArticles: StateFlow<List<Article>> = articles.combine(prefs) { list, _ ->
        list.filter { it.isSaved }.sortedByDescending { it.publishedAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val feedItems: StateFlow<List<FeedItem>> = combine(
        articles,
        clusters,
        prefs,
        filter
    ) { allArticles, allClusters, userPrefs, f ->
        val nowMs = System.currentTimeMillis()
        val last24hCutoff = nowMs - 24L * 3_600_000L
        val matchesFilter: (Article) -> Boolean = { a ->
            val okFolder = f.folderId == null || a.folderId == f.folderId
            val okTag = f.tag == null || a.tags.any { it.equals(f.tag, ignoreCase = true) }
            val okUnread = !f.unreadOnly || !a.isRead
            val okPapers = !f.papersOnly || a.isResearchPaper
            val okToday = !f.todayOnly || a.publishedAt >= last24hCutoff
            val okQuery = f.query.isBlank() ||
                a.title.contains(f.query, ignoreCase = true) ||
                a.subtitle.contains(f.query, ignoreCase = true) ||
                a.sourceName.contains(f.query, ignoreCase = true)
            okFolder && okTag && okUnread && okPapers && okToday && okQuery
        }

        when (userPrefs.sortRule) {
            SortRule.TIMELINE -> {
                val out = mutableListOf<FeedItem>()
                allClusters.forEach { cluster ->
                    val filteredClusterArticles = cluster.articles.filter(matchesFilter)
                    if (filteredClusterArticles.size >= 2) {
                        out.add(FeedItem.StoryCard(cluster.copy(articles = filteredClusterArticles)))
                    } else {
                        filteredClusterArticles.forEach { out.add(FeedItem.SingleArticle(it)) }
                    }
                }
                allArticles
                    .filter { it.storyClusterId == null && matchesFilter(it) }
                    .forEach { out.add(FeedItem.SingleArticle(it)) }
                out.sortedByDescending { it.sortTimestamp }
            }

            SortRule.NEWEST -> allArticles.filter(matchesFilter)
                .sortedByDescending { it.publishedAt }
                .map { FeedItem.SingleArticle(it) }

            SortRule.OLDEST -> allArticles.filter(matchesFilter)
                .sortedBy { it.publishedAt }
                .map { FeedItem.SingleArticle(it) }

            SortRule.UNREAD_FIRST -> allArticles.filter(matchesFilter)
                .sortedWith(compareBy<Article> { it.isRead }.thenByDescending { it.publishedAt })
                .map { FeedItem.SingleArticle(it) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Sync DataStore theme -> synchronous bootPrefs mirror for upgrades from older versions
            val loadedPrefs = repository.prefsFlow.first()
            repository.preferences.cacheThemeModeSync(loadedPrefs.readerTheme)
            val currentArticles = repository.articlesFlow.first()
            if (currentArticles.isEmpty()) {
                refreshFeeds(silent = false)
            } else {
                _hasSyncedOnce.value = true
            }
        }
    }

    fun observeArticle(id: String) = repository.observeArticle(id)
    fun observeHighlightsForArticle(articleId: String) = repository.observeHighlightsForArticle(articleId)

    fun selectFolder(folderId: String?) {
        _filter.value = _filter.value.copy(folderId = folderId)
    }

    fun selectTag(tag: String?) {
        _filter.value = _filter.value.copy(tag = if (_filter.value.tag == tag) null else tag)
    }

    fun toggleUnreadOnly() {
        _filter.value = _filter.value.copy(unreadOnly = !_filter.value.unreadOnly)
    }

    fun togglePapersOnly() {
        _filter.value = _filter.value.copy(papersOnly = !_filter.value.papersOnly)
    }

    fun toggleTodayOnly() {
        _filter.value = _filter.value.copy(todayOnly = !_filter.value.todayOnly)
    }

    fun clearQuickFilters() {
        _filter.value = FeedFilterState(query = _filter.value.query)
    }

    fun setSearchQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun openQuickTake(article: Article) {
        _quickTakeArticle.value = article
    }

    fun dismissQuickTake() {
        _quickTakeArticle.value = null
    }

    fun toggleSaved(article: Article) {
        viewModelScope.launch {
            repository.toggleSaved(article.id, article.isSaved)
            emitToast(
                if (!article.isSaved) "Saved for calm reading" else "Removed from Saved",
                if (!article.isSaved) FeedbackTone.SUCCESS else FeedbackTone.INFO
            )
        }
    }

    fun markRead(articleId: String, isRead: Boolean) {
        viewModelScope.launch { repository.setRead(articleId, isRead) }
    }

    fun saveScrollProgress(articleId: String, index: Int, offset: Int, progress: Float) {
        viewModelScope.launch {
            repository.saveScrollProgress(articleId, index, offset, progress)
        }
    }

    fun markClusterRead(clusterId: String) {
        viewModelScope.launch {
            repository.markClusterRead(clusterId)
            emitToast("Story timeline marked read", FeedbackTone.SUCCESS)
        }
    }

    fun markFolderRead(folderId: String) {
        viewModelScope.launch {
            repository.markFolderRead(folderId)
            emitToast("Folder marked read", FeedbackTone.SUCCESS)
        }
    }

    fun setFeedEnabled(feed: FeedSource, enabled: Boolean) {
        viewModelScope.launch {
            repository.setFeedEnabled(feed.id, enabled)
            emitToast(
                if (enabled) "${feed.title} turned on" else "${feed.title} paused",
                if (enabled) FeedbackTone.SUCCESS else FeedbackTone.INFO
            )
            if (enabled && feed.articleCount == 0) {
                refreshFeeds(silent = true)
            }
        }
    }

    fun setFolderFeedsEnabled(folderId: String, folderName: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setFolderFeedsEnabled(folderId, enabled)
            emitToast(
                if (enabled) "All $folderName feeds enabled" else "All $folderName feeds paused",
                FeedbackTone.INFO
            )
        }
    }

    fun refreshFeeds(silent: Boolean = false) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = repository.refreshEnabledFeeds(prefs.value.autoPruneDays)
            _isRefreshing.value = false
            _hasSyncedOnce.value = true
            if (!silent) {
                result.onSuccess { count ->
                    emitToast(
                        if (count > 0) "Synced $count stories & papers" else "Everything is up to date",
                        FeedbackTone.SUCCESS
                    )
                }.onFailure { err ->
                    emitToast(err.message ?: "Offline — showing cached stories", FeedbackTone.ERROR)
                }
            }
        }
    }

    fun addFolder(name: String, emoji: String, accentHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addFolder(name, emoji.ifBlank { "📄" }, accentHex)
            emitToast("Created folder \"$name\"", FeedbackTone.SUCCESS)
        }
    }

    fun addFeed(url: String, folderId: String, customTitle: String?, onDone: (Boolean) -> Unit) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val res = repository.addFeed(url, folderId, customTitle)
            _isRefreshing.value = false
            res.onSuccess { msg ->
                emitToast(msg, FeedbackTone.SUCCESS)
                onDone(true)
            }.onFailure { err ->
                emitToast("Could not add feed: ${err.message}", FeedbackTone.ERROR)
                onDone(false)
            }
        }
    }

    fun deleteFeed(feedId: String) {
        viewModelScope.launch {
            repository.deleteFeed(feedId)
            emitToast("Feed removed", FeedbackTone.INFO)
        }
    }

    fun loadFullArticle(article: Article, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.fetchFullReadableArticle(article)
            onDone?.invoke()
        }
    }

    suspend fun translateParagraph(
        articleId: String,
        paragraphIndex: Int,
        sourceText: String,
        direction: TranslationDirection
    ): Result<String> = repository.translateParagraph(articleId, paragraphIndex, sourceText, direction)

    fun saveHighlight(article: Article, paragraphIndex: Int, quoteText: String, note: String) {
        viewModelScope.launch {
            repository.saveHighlight(article, paragraphIndex, quoteText, note)
            emitToast(
                if (note.isNotBlank()) "Highlight & note saved" else "Paragraph highlighted",
                FeedbackTone.SUCCESS
            )
        }
    }

    fun deleteHighlight(highlightId: String) {
        viewModelScope.launch {
            repository.deleteHighlight(highlightId)
            emitToast("Highlight removed", FeedbackTone.INFO)
        }
    }

    fun exportEpub(context: Context, article: Article, includeInlineHindi: Boolean) {
        viewModelScope.launch {
            val artHighlights = repository.observeHighlightsForArticle(article.id).first()
            EpubExporter.createEpubFile(context, article, includeInlineHindi, artHighlights)
                .onSuccess { file ->
                    EpubExporter.shareEpub(context, file, article.title)
                }
                .onFailure { err ->
                    emitToast("EPUB export failed: ${err.message}", FeedbackTone.ERROR)
                }
        }
    }

    private fun emitToast(message: String, tone: FeedbackTone) {
        _feedback.tryEmit(FeedbackToast(message = message, tone = tone))
    }

    // Preferences
    fun setFeedLayout(layout: FeedLayout) = viewModelScope.launch { repository.preferences.setFeedLayout(layout) }
    fun setSortRule(rule: SortRule) = viewModelScope.launch { repository.preferences.setSortRule(rule) }
    fun setStartScreen(screen: StartScreen) = viewModelScope.launch { repository.preferences.setStartScreen(screen) }
    fun setReaderTheme(mode: ReaderThemeMode) = viewModelScope.launch { repository.preferences.setReaderTheme(mode) }
    fun setReaderFont(font: ReaderFont) = viewModelScope.launch { repository.preferences.setReaderFont(font) }
    fun setFontSize(sizeSp: Float) = viewModelScope.launch { repository.preferences.setFontSize(sizeSp) }
    fun setLineHeight(multiplier: Float) = viewModelScope.launch { repository.preferences.setLineHeight(multiplier) }
    fun setHorizontalMargin(marginDp: Float) = viewModelScope.launch { repository.preferences.setHorizontalMargin(marginDp) }
    fun setTapToTranslateEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setTapToTranslateEnabled(enabled)
        emitToast(if (enabled) "Tap paragraph for Hindi enabled" else "Tap-to-translate turned off", FeedbackTone.INFO)
    }
    fun setTranslationDirection(direction: TranslationDirection) = viewModelScope.launch {
        repository.preferences.setTranslationDirection(direction)
    }
    fun setShowQuickTakeHints(show: Boolean) = viewModelScope.launch {
        repository.preferences.setShowQuickTakeHints(show)
    }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferences.setHapticsEnabled(enabled)
    }
    fun setAutoPruneDays(days: Int) = viewModelScope.launch {
        repository.preferences.setAutoPruneDays(days)
    }
}
