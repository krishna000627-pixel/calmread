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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FeedFilterState(
    val folderId: String? = null,
    val tag: String? = null,
    val unreadOnly: Boolean = false,
    val query: String = ""
)

class CalmReadViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as CalmReadApp).repository

    val prefs: StateFlow<UserPreferences> = repository.prefsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserPreferences()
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

    private val _filter = MutableStateFlow(FeedFilterState())
    val filter: StateFlow<FeedFilterState> = _filter.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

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
        val matchesFilter: (Article) -> Boolean = { a ->
            val okFolder = f.folderId == null || a.folderId == f.folderId
            val okTag = f.tag == null || a.tags.any { it.equals(f.tag, ignoreCase = true) }
            val okUnread = !f.unreadOnly || !a.isRead
            val okQuery = f.query.isBlank() ||
                a.title.contains(f.query, ignoreCase = true) ||
                a.subtitle.contains(f.query, ignoreCase = true) ||
                a.sourceName.contains(f.query, ignoreCase = true)
            okFolder && okTag && okUnread && okQuery
        }

        val items = when (userPrefs.sortRule) {
            SortRule.TIMELINE -> {
                val clusteredIds = mutableSetOf<String>()
                val out = mutableListOf<FeedItem>()
                allClusters.forEach { cluster ->
                    val filteredClusterArticles = cluster.articles.filter(matchesFilter)
                    if (filteredClusterArticles.isNotEmpty()) {
                        filteredClusterArticles.forEach { clusteredIds.add(it.id) }
                        out.add(FeedItem.StoryCard(cluster.copy(articles = filteredClusterArticles)))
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
        items
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun observeArticle(id: String) = repository.observeArticle(id)

    fun selectFolder(folderId: String?) {
        _filter.value = _filter.value.copy(folderId = folderId)
    }

    fun selectTag(tag: String?) {
        _filter.value = _filter.value.copy(tag = if (_filter.value.tag == tag) null else tag)
    }

    fun toggleUnreadOnly() {
        _filter.value = _filter.value.copy(unreadOnly = !_filter.value.unreadOnly)
    }

    fun setSearchQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun clearFilters() {
        _filter.value = FeedFilterState()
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
            _messages.tryEmit(if (!article.isSaved) "Saved for quiet reading" else "Removed from Saved")
        }
    }

    fun markRead(articleId: String, isRead: Boolean) {
        viewModelScope.launch {
            repository.setRead(articleId, isRead)
        }
    }

    fun markClusterRead(clusterId: String) {
        viewModelScope.launch {
            repository.markClusterRead(clusterId)
            _messages.tryEmit("Marked story timeline as read")
        }
    }

    fun markFolderRead(folderId: String) {
        viewModelScope.launch {
            repository.markFolderRead(folderId)
            _messages.tryEmit("Marked folder as read")
        }
    }

    fun refreshFeeds() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = repository.refreshAllFeeds()
            result.onSuccess { count ->
                _messages.tryEmit(if (count > 0) "Synced $count recent entries" else "Already up to date")
            }.onFailure { err ->
                _messages.tryEmit(err.message ?: "Offline mode — showing cached stories")
            }
            _isRefreshing.value = false
        }
    }

    fun addFolder(name: String, emoji: String, accentHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addFolder(name, emoji.ifBlank { "📄" }, accentHex)
            _messages.tryEmit("Created folder \"$name\"")
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            if (_filter.value.folderId == folderId) selectFolder(null)
            _messages.tryEmit("Folder removed")
        }
    }

    fun addFeed(url: String, folderId: String, customTitle: String?, onDone: (Boolean) -> Unit) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val res = repository.addFeed(url, folderId, customTitle)
            _isRefreshing.value = false
            res.onSuccess { msg ->
                _messages.tryEmit(msg)
                onDone(true)
            }.onFailure { err ->
                _messages.tryEmit("Could not add feed: ${err.message}")
                onDone(false)
            }
        }
    }

    fun deleteFeed(feedId: String) {
        viewModelScope.launch {
            repository.deleteFeed(feedId)
            _messages.tryEmit("Feed removed")
        }
    }

    fun loadFullArticle(article: Article) {
        viewModelScope.launch {
            repository.fetchFullReadableArticle(article)
                .onFailure {
                    _messages.tryEmit("Using cached article copy")
                }
        }
    }

    suspend fun translateParagraph(
        articleId: String,
        paragraphIndex: Int,
        sourceText: String,
        direction: TranslationDirection
    ): Result<String> = repository.translateParagraph(articleId, paragraphIndex, sourceText, direction)

    fun exportEpub(context: Context, article: Article, includeInlineHindi: Boolean) {
        viewModelScope.launch {
            EpubExporter.createEpubFile(context, article, includeInlineHindi)
                .onSuccess { file ->
                    EpubExporter.shareEpub(context, file, article.title)
                }
                .onFailure { err ->
                    _messages.tryEmit("EPUB export failed: ${err.message}")
                }
        }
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
    fun setTranslationDirection(direction: TranslationDirection) = viewModelScope.launch {
        repository.preferences.setTranslationDirection(direction)
    }
    fun setShowQuickTakeHints(show: Boolean) = viewModelScope.launch {
        repository.preferences.setShowQuickTakeHints(show)
    }
}
