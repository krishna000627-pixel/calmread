package com.calmread.app.data.repository

import com.calmread.app.data.local.ArticleEntity
import com.calmread.app.data.local.CalmReadDatabase
import com.calmread.app.data.local.FeedSourceEntity
import com.calmread.app.data.local.FolderEntity
import com.calmread.app.data.local.HighlightEntity
import com.calmread.app.data.local.PreferencesStore
import com.calmread.app.data.network.ArticleExtractor
import com.calmread.app.data.network.RssFeedParser
import com.calmread.app.data.network.TranslationService
import com.calmread.app.data.seed.Encoding
import com.calmread.app.data.seed.SeedData
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.FeedSource
import com.calmread.app.domain.model.Folder
import com.calmread.app.domain.model.Highlight
import com.calmread.app.domain.model.ParagraphBlock
import com.calmread.app.domain.model.StoryCluster
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class CalmReadRepository(
    private val db: CalmReadDatabase,
    val preferences: PreferencesStore,
    private val rssParser: RssFeedParser = RssFeedParser(),
    private val articleExtractor: ArticleExtractor = ArticleExtractor(),
    private val translationService: TranslationService = TranslationService()
) {
    val prefsFlow: Flow<UserPreferences> = preferences.preferencesFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (db.folderDao().count() == 0) {
            db.folderDao().upsertAll(SeedData.folders)
        }
        // Always ensure our curated free RSS catalog exists (ignore keeps user toggles intact)
        db.feedDao().insertAllIgnore(SeedData.feeds)
        db.articleDao().removeLegacyMockArticles()
    }

    val articlesFlow: Flow<List<Article>> = combine(
        db.articleDao().observeAll(),
        db.feedDao().observeEnabledIds()
    ) { list, enabledIds ->
        val enabledSet = enabledIds.toSet()
        list.filter { it.feedId in enabledSet || it.isSaved }
            .map { it.toDomain() }
    }

    val clustersFlow: Flow<List<StoryCluster>> = combine(
        db.storyClusterDao().observeAll(),
        articlesFlow
    ) { clusterEntities, articles ->
        val grouped = articles.filter { it.storyClusterId != null }.groupBy { it.storyClusterId }
        clusterEntities.mapNotNull { entity ->
            val clusterArticles = grouped[entity.id].orEmpty()
            if (clusterArticles.size < 2) null
            else StoryCluster(
                id = entity.id,
                title = entity.title,
                summary = entity.summary,
                categoryTag = entity.categoryTag,
                folderId = entity.folderId,
                accentHex = entity.accentHex,
                updatedAt = maxOf(entity.updatedAt, clusterArticles.maxOf { it.publishedAt }),
                articles = clusterArticles.sortedByDescending { it.publishedAt }
            )
        }.sortedByDescending { it.updatedAt }
    }

    val foldersFlow: Flow<List<Folder>> = combine(
        db.folderDao().observeAll(),
        db.feedDao().observeAll(),
        db.articleDao().observeAll()
    ) { folderEntities, feeds, articles ->
        val enabledSet = feeds.filter { it.isEnabled }.map { it.id }.toSet()
        folderEntities.map { f ->
            val folderFeeds = feeds.filter { it.folderId == f.id }
            Folder(
                id = f.id,
                name = f.name,
                iconEmoji = f.iconEmoji,
                accentHex = f.accentHex,
                feedCount = folderFeeds.size,
                activeFeedCount = folderFeeds.count { it.isEnabled },
                unreadCount = articles.count { it.folderId == f.id && it.feedId in enabledSet && !it.isRead }
            )
        }
    }

    val feedsFlow: Flow<List<FeedSource>> = combine(
        db.feedDao().observeAll(),
        db.articleDao().observeAll()
    ) { list, articles ->
        val counts = articles.groupingBy { it.feedId }.eachCount()
        list.map {
            FeedSource(
                id = it.id,
                title = it.title,
                description = it.description,
                url = it.url,
                folderId = it.folderId,
                siteUrl = it.siteUrl,
                lastSyncedAt = it.lastSyncedAt,
                badgeColorHex = it.badgeColorHex,
                isEnabled = it.isEnabled,
                isResearchSource = it.isResearchSource,
                lastError = it.lastError,
                articleCount = counts[it.id] ?: 0
            )
        }
    }

    val highlightsFlow: Flow<List<Highlight>> = db.highlightDao().observeAll().map { list ->
        list.map { it.toDomain() }
    }

    fun observeHighlightsForArticle(articleId: String): Flow<List<Highlight>> =
        db.highlightDao().observeForArticle(articleId).map { list -> list.map { it.toDomain() } }

    fun observeArticle(id: String): Flow<Article?> =
        db.articleDao().observeById(id).map { it?.toDomain() }

    suspend fun toggleSaved(articleId: String, current: Boolean) = withContext(Dispatchers.IO) {
        db.articleDao().setSaved(articleId, !current)
    }

    suspend fun setRead(articleId: String, isRead: Boolean) = withContext(Dispatchers.IO) {
        db.articleDao().setRead(articleId, isRead)
    }

    suspend fun saveScrollProgress(articleId: String, index: Int, offset: Int, progress: Float) =
        withContext(Dispatchers.IO) {
            db.articleDao().saveScrollProgress(articleId, index, offset, progress.coerceIn(0f, 1f))
        }

    suspend fun markClusterRead(clusterId: String) = withContext(Dispatchers.IO) {
        db.articleDao().markClusterRead(clusterId)
    }

    suspend fun markFolderRead(folderId: String) = withContext(Dispatchers.IO) {
        db.articleDao().markFolderRead(folderId)
    }

    suspend fun setFeedEnabled(feedId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        db.feedDao().setEnabled(feedId, enabled)
    }

    suspend fun setFolderFeedsEnabled(folderId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        db.feedDao().setFolderEnabled(folderId, enabled)
    }

    suspend fun addFolder(name: String, emoji: String, accentHex: Long) = withContext(Dispatchers.IO) {
        val id = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank {
            "folder_${UUID.randomUUID().toString().take(6)}"
        }
        db.folderDao().upsert(FolderEntity(id, name.trim(), emoji, accentHex))
    }

    suspend fun addFeed(url: String, folderId: String, customTitle: String? = null): Result<String> =
        withContext(Dispatchers.IO) {
            val normalizedUrl = url.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            val parsed = rssParser.fetchAndParse(normalizedUrl, allowAutoDiscovery = true)
            parsed.map { result ->
                val feedId = "f_${UUID.randomUUID().toString().take(8)}"
                val title = customTitle?.takeIf { it.isNotBlank() } ?: result.feedTitle
                val palette = accentPalette.random()
                val isResearch = folderId == "research" || normalizedUrl.contains("arxiv") ||
                    normalizedUrl.contains("sciencedaily") || normalizedUrl.contains("phys.org")
                val feedEntity = FeedSourceEntity(
                    id = feedId,
                    title = title,
                    description = "Custom RSS subscription",
                    url = result.resolvedFeedUrl,
                    folderId = folderId,
                    siteUrl = result.siteUrl,
                    lastSyncedAt = System.currentTimeMillis(),
                    badgeColorHex = palette,
                    isEnabled = true,
                    isResearchSource = isResearch
                )
                db.feedDao().upsert(feedEntity)

                val newArticles = result.items.map { item ->
                    itemToEntity(item, feedId, title, palette, folderId, isResearch)
                }
                db.articleDao().insertAllIgnore(newArticles)
                rebuildStoryClusters()
                "Subscribed to $title (${newArticles.size} articles)"
            }
        }

    suspend fun deleteFeed(feedId: String) = withContext(Dispatchers.IO) {
        db.feedDao().deleteById(feedId)
    }

    suspend fun refreshEnabledFeeds(pruneDays: Int = 14): Result<Int> = withContext(Dispatchers.IO) {
        val enabledFeeds = db.feedDao().getEnabled()
        if (enabledFeeds.isEmpty()) {
            return@withContext Result.failure(Exception("All RSS feeds are paused. Enable one in Settings → Manage RSS Feeds."))
        }

        val now = System.currentTimeMillis()
        val outcomes = coroutineScope {
            enabledFeeds.map { feed ->
                async {
                    val result = rssParser.fetchAndParse(feed.url, allowAutoDiscovery = false)
                    if (result.isSuccess) {
                        val data = result.getOrThrow()
                        val mapped = data.items.map { item ->
                            itemToEntity(
                                item = item,
                                feedId = feed.id,
                                sourceName = feed.title,
                                accentHex = feed.badgeColorHex,
                                folderId = feed.folderId,
                                isResearch = feed.isResearchSource
                            )
                        }
                        db.articleDao().insertAllIgnore(mapped)
                        db.feedDao().markSyncSuccess(feed.id, now)
                        mapped.size
                    } else {
                        val err = result.exceptionOrNull()?.message ?: "Unable to reach feed"
                        db.feedDao().markSyncError(feed.id, err.take(80))
                        -1
                    }
                }
            }.awaitAll()
        }

        val successes = outcomes.count { it >= 0 }
        val total = outcomes.filter { it >= 0 }.sum()
        if (successes > 0) {
            val cutoff = now - pruneDays * 24L * 3_600_000L
            db.articleDao().pruneOlderThan(cutoff)
            rebuildStoryClusters()
        }

        if (successes == 0) {
            Result.failure(Exception("Could not reach feeds. Showing cached stories."))
        } else {
            Result.success(total)
        }
    }

    private suspend fun rebuildStoryClusters() {
        val recent = db.articleDao().getRecent()
        val result = StoryClusterer.cluster(recent)
        db.storyClusterDao().clearAll()
        if (result.clusters.isNotEmpty()) {
            db.storyClusterDao().upsertAll(result.clusters)
        }
        result.assignments.forEach { (articleId, clusterId) ->
            db.articleDao().setClusterId(articleId, clusterId)
        }
    }

    suspend fun fetchFullReadableArticle(article: Article): Result<Article> = withContext(Dispatchers.IO) {
        if (article.isResearchPaper && article.url.contains("arxiv.org")) {
            // arXiv RSS abstracts are already clean complete summaries!
            return@withContext Result.success(article)
        }
        articleExtractor.extractParagraphs(article.url).map { paragraphs ->
            val entity = db.articleDao().getById(article.id) ?: return@map article
            val words = paragraphs.sumOf { it.split(" ").size }
            val updated = entity.copy(
                paragraphsEncoded = Encoding.join(paragraphs),
                readingMinutes = (words / 180).coerceAtLeast(1),
                quickTakeJoined = Encoding.join(buildQuickTake(paragraphs, article.subtitle))
            )
            db.articleDao().upsertAll(listOf(updated))
            updated.toDomain()
        }
    }

    suspend fun translateParagraph(
        articleId: String,
        paragraphIndex: Int,
        sourceText: String,
        direction: TranslationDirection
    ): Result<String> = withContext(Dispatchers.IO) {
        val entity = db.articleDao().getById(articleId)
        val existingList = entity?.let { Encoding.split(it.translationsHiEncoded) }.orEmpty().toMutableList()
        val cached = existingList.getOrNull(paragraphIndex)
        if (direction == TranslationDirection.EN_TO_HI && !cached.isNullOrBlank()) {
            return@withContext Result.success(cached)
        }
        translationService.translateParagraph(sourceText, direction).onSuccess { translated ->
            if (entity != null && direction == TranslationDirection.EN_TO_HI) {
                while (existingList.size <= paragraphIndex) existingList.add("")
                existingList[paragraphIndex] = translated
                db.articleDao().updateTranslations(articleId, Encoding.join(existingList))
            }
        }
    }

    suspend fun saveHighlight(
        article: Article,
        paragraphIndex: Int,
        quoteText: String,
        note: String
    ) = withContext(Dispatchers.IO) {
        val id = "${article.id}_p$paragraphIndex"
        db.highlightDao().upsert(
            HighlightEntity(
                id = id,
                articleId = article.id,
                articleTitle = article.title,
                sourceName = article.sourceName,
                paragraphIndex = paragraphIndex,
                quoteText = quoteText.trim(),
                note = note.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHighlight(highlightId: String) = withContext(Dispatchers.IO) {
        db.highlightDao().deleteById(highlightId)
    }

    private fun itemToEntity(
        item: com.calmread.app.data.network.ParsedRssArticle,
        feedId: String,
        sourceName: String,
        accentHex: Long,
        folderId: String,
        isResearch: Boolean
    ): ArticleEntity {
        val words = item.paragraphs.sumOf { it.split(" ").size }
        val defaultTag = when {
            isResearch -> "Paper"
            folderId == "business" -> "Business"
            else -> "Tech"
        }
        return ArticleEntity(
            id = item.id,
            storyClusterId = null,
            feedId = feedId,
            sourceName = sourceName,
            sourceAccentHex = accentHex,
            title = item.title,
            titleHi = null,
            subtitle = item.subtitle,
            author = item.author,
            url = item.url,
            imageUrl = item.imageUrl,
            publishedAt = item.publishedAt,
            readingMinutes = (words / 180).coerceAtLeast(1),
            tagsJoined = Encoding.join(item.tags.ifEmpty { listOf(defaultTag) }),
            folderId = folderId,
            quickTakeJoined = Encoding.join(buildQuickTake(item.paragraphs, item.subtitle)),
            paragraphsEncoded = Encoding.join(item.paragraphs),
            translationsHiEncoded = "",
            coverPaletteHex = accentHex,
            isRead = false,
            isSaved = false,
            isOfflineReady = true,
            isResearchPaper = isResearch
        )
    }

    private fun buildQuickTake(paragraphs: List<String>, fallbackSubtitle: String): List<String> {
        val sentences = paragraphs.take(5)
            .flatMap { it.split(Regex("(?<=[.!?])\\s+")) }
            .map { it.trim() }
            .filter { it.length in 35..185 }
        return when {
            sentences.size >= 3 -> listOf(sentences.first(), sentences[sentences.size / 2], sentences.last()).distinct()
            sentences.isNotEmpty() -> sentences
            else -> listOf(fallbackSubtitle.ifBlank { "Open the article for the full clean reading view." })
        }
    }

    private fun ArticleEntity.toDomain(): Article {
        val paragraphs = Encoding.split(paragraphsEncoded)
        val hiList = Encoding.split(translationsHiEncoded)
        val blocks = paragraphs.mapIndexed { idx, text ->
            ParagraphBlock(
                index = idx,
                text = text,
                cachedTranslationHi = hiList.getOrNull(idx)?.takeIf { it.isNotBlank() }
            )
        }
        return Article(
            id = id,
            storyClusterId = storyClusterId,
            feedId = feedId,
            sourceName = sourceName,
            sourceAccentHex = sourceAccentHex,
            title = title,
            titleHi = titleHi,
            subtitle = subtitle,
            author = author,
            url = url,
            imageUrl = imageUrl,
            publishedAt = publishedAt,
            readingMinutes = readingMinutes,
            tags = Encoding.split(tagsJoined).filter { it.isNotBlank() },
            folderId = folderId,
            quickTakeBullets = Encoding.split(quickTakeJoined).filter { it.isNotBlank() },
            paragraphs = blocks,
            coverPaletteHex = coverPaletteHex,
            isRead = isRead,
            isSaved = isSaved,
            isOfflineReady = isOfflineReady,
            isResearchPaper = isResearchPaper,
            scrollIndex = scrollIndex,
            scrollOffset = scrollOffset,
            readProgress = readProgress
        )
    }

    private fun HighlightEntity.toDomain(): Highlight = Highlight(
        id = id,
        articleId = articleId,
        articleTitle = articleTitle,
        sourceName = sourceName,
        paragraphIndex = paragraphIndex,
        quoteText = quoteText,
        note = note,
        createdAt = createdAt
    )

    companion object {
        private val accentPalette = listOf(
            0xFF2D5A4CL,
            0xFF2F5575L,
            0xFF6B4F43L,
            0xFF6D4C6BL,
            0xFF8A4B2AL,
            0xFF3B6064L
        )
    }
}
