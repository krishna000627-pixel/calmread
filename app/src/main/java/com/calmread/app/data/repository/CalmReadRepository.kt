package com.calmread.app.data.repository

import com.calmread.app.data.local.ArticleEntity
import com.calmread.app.data.local.CalmReadDatabase
import com.calmread.app.data.local.FeedSourceEntity
import com.calmread.app.data.local.FolderEntity
import com.calmread.app.data.local.PreferencesStore
import com.calmread.app.data.network.ArticleExtractor
import com.calmread.app.data.network.RssFeedParser
import com.calmread.app.data.network.TranslationService
import com.calmread.app.data.seed.Encoding
import com.calmread.app.data.seed.SeedData
import com.calmread.app.domain.model.Article
import com.calmread.app.domain.model.FeedSource
import com.calmread.app.domain.model.Folder
import com.calmread.app.domain.model.ParagraphBlock
import com.calmread.app.domain.model.StoryCluster
import com.calmread.app.domain.model.TranslationDirection
import com.calmread.app.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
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
            db.feedDao().upsertAll(SeedData.feeds)
            db.storyClusterDao().upsertAll(SeedData.clusters)
        }
        if (db.articleDao().count() == 0) {
            db.articleDao().insertAllIgnore(SeedData.articles)
        }
    }

    val articlesFlow: Flow<List<Article>> = db.articleDao().observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val clustersFlow: Flow<List<StoryCluster>> = combine(
        db.storyClusterDao().observeAll(),
        articlesFlow
    ) { clusterEntities, articles ->
        val grouped = articles.filter { it.storyClusterId != null }.groupBy { it.storyClusterId }
        clusterEntities.mapNotNull { entity ->
            val clusterArticles = grouped[entity.id].orEmpty()
            if (clusterArticles.isEmpty()) null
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
        folderEntities.map { f ->
            Folder(
                id = f.id,
                name = f.name,
                iconEmoji = f.iconEmoji,
                accentHex = f.accentHex,
                feedCount = feeds.count { it.folderId == f.id },
                unreadCount = articles.count { it.folderId == f.id && !it.isRead }
            )
        }
    }

    val feedsFlow: Flow<List<FeedSource>> = db.feedDao().observeAll().map { list ->
        list.map {
            FeedSource(
                id = it.id,
                title = it.title,
                url = it.url,
                folderId = it.folderId,
                siteUrl = it.siteUrl,
                lastSyncedAt = it.lastSyncedAt,
                badgeColorHex = it.badgeColorHex
            )
        }
    }

    fun observeArticle(id: String): Flow<Article?> =
        db.articleDao().observeById(id).map { it?.toDomain() }

    suspend fun toggleSaved(articleId: String, current: Boolean) = withContext(Dispatchers.IO) {
        db.articleDao().setSaved(articleId, !current)
    }

    suspend fun setRead(articleId: String, isRead: Boolean) = withContext(Dispatchers.IO) {
        db.articleDao().setRead(articleId, isRead)
    }

    suspend fun markClusterRead(clusterId: String) = withContext(Dispatchers.IO) {
        db.articleDao().markClusterRead(clusterId)
    }

    suspend fun markFolderRead(folderId: String) = withContext(Dispatchers.IO) {
        db.articleDao().markFolderRead(folderId)
    }

    suspend fun addFolder(name: String, emoji: String, accentHex: Long) = withContext(Dispatchers.IO) {
        val id = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank {
            "folder_${UUID.randomUUID().toString().take(6)}"
        }
        db.folderDao().upsert(FolderEntity(id, name.trim(), emoji, accentHex))
    }

    suspend fun deleteFolder(folderId: String) = withContext(Dispatchers.IO) {
        db.folderDao().deleteById(folderId)
    }

    suspend fun addFeed(url: String, folderId: String, customTitle: String? = null): Result<String> =
        withContext(Dispatchers.IO) {
            val normalizedUrl = url.trim().let {
                if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            val parsed = rssParser.fetchAndParse(normalizedUrl)
            parsed.map { result ->
                val feedId = "f_${UUID.randomUUID().toString().take(8)}"
                val title = customTitle?.takeIf { it.isNotBlank() } ?: result.feedTitle
                val palette = accentPalette.random()
                val feedEntity = FeedSourceEntity(
                    id = feedId,
                    title = title,
                    url = normalizedUrl,
                    folderId = folderId,
                    siteUrl = result.siteUrl,
                    lastSyncedAt = System.currentTimeMillis(),
                    badgeColorHex = palette
                )
                db.feedDao().upsert(feedEntity)

                val newArticles = result.items.map { item ->
                    val words = item.paragraphs.sumOf { it.split(" ").size }
                    val bullets = buildQuickTake(item.paragraphs, item.subtitle)
                    ArticleEntity(
                        id = item.id,
                        storyClusterId = null,
                        feedId = feedId,
                        sourceName = title,
                        sourceAccentHex = palette,
                        title = item.title,
                        titleHi = null,
                        subtitle = item.subtitle,
                        author = item.author,
                        url = item.url,
                        publishedAt = item.publishedAt,
                        readingMinutes = (words / 180).coerceAtLeast(1),
                        tagsJoined = Encoding.join(item.tags.ifEmpty { listOf("RSS") }),
                        folderId = folderId,
                        quickTakeJoined = Encoding.join(bullets),
                        paragraphsEncoded = Encoding.join(item.paragraphs),
                        translationsHiEncoded = "",
                        coverPaletteHex = palette,
                        isRead = false,
                        isSaved = false,
                        isOfflineReady = true
                    )
                }
                db.articleDao().insertAllIgnore(newArticles)
                "Added $title (${newArticles.size} articles)"
            }
        }

    suspend fun deleteFeed(feedId: String) = withContext(Dispatchers.IO) {
        db.feedDao().deleteById(feedId)
    }

    suspend fun refreshAllFeeds(): Result<Int> = withContext(Dispatchers.IO) {
        val feeds = db.feedDao().getAll()
        var totalFetched = 0
        var successes = 0
        for (feed in feeds) {
            val result = rssParser.fetchAndParse(feed.url)
            if (result.isSuccess) {
                successes++
                val data = result.getOrThrow()
                val mapped = data.items.map { item ->
                    val words = item.paragraphs.sumOf { it.split(" ").size }
                    ArticleEntity(
                        id = item.id,
                        storyClusterId = null,
                        feedId = feed.id,
                        sourceName = feed.title,
                        sourceAccentHex = feed.badgeColorHex,
                        title = item.title,
                        titleHi = null,
                        subtitle = item.subtitle,
                        author = item.author,
                        url = item.url,
                        publishedAt = item.publishedAt,
                        readingMinutes = (words / 180).coerceAtLeast(1),
                        tagsJoined = Encoding.join(item.tags.ifEmpty { listOf("News") }),
                        folderId = feed.folderId,
                        quickTakeJoined = Encoding.join(buildQuickTake(item.paragraphs, item.subtitle)),
                        paragraphsEncoded = Encoding.join(item.paragraphs),
                        translationsHiEncoded = "",
                        coverPaletteHex = feed.badgeColorHex,
                        isRead = false,
                        isSaved = false,
                        isOfflineReady = true
                    )
                }
                db.articleDao().insertAllIgnore(mapped)
                db.feedDao().updateSyncedAt(feed.id, System.currentTimeMillis())
                totalFetched += mapped.size
            }
        }
        if (successes == 0 && feeds.isNotEmpty()) {
            Result.failure(Exception("Could not reach feeds right now. Showing offline stories."))
        } else {
            Result.success(totalFetched)
        }
    }

    suspend fun fetchFullReadableArticle(article: Article): Result<Article> = withContext(Dispatchers.IO) {
        if (article.url.contains("example.com")) {
            return@withContext Result.success(article)
        }
        articleExtractor.extractParagraphs(article.url).map { paragraphs ->
            val entity = db.articleDao().getById(article.id) ?: return@map article
            val updated = entity.copy(
                paragraphsEncoded = Encoding.join(paragraphs),
                readingMinutes = (paragraphs.sumOf { it.split(" ").size } / 180).coerceAtLeast(1),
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

    private fun buildQuickTake(paragraphs: List<String>, fallbackSubtitle: String): List<String> {
        val sentences = paragraphs.take(4)
            .flatMap { it.split(Regex("(?<=[.!?])\\s+")) }
            .map { it.trim() }
            .filter { it.length in 35..170 }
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
            publishedAt = publishedAt,
            readingMinutes = readingMinutes,
            tags = Encoding.split(tagsJoined).filter { it.isNotBlank() },
            folderId = folderId,
            quickTakeBullets = Encoding.split(quickTakeJoined).filter { it.isNotBlank() },
            paragraphs = blocks,
            coverPaletteHex = coverPaletteHex,
            isRead = isRead,
            isSaved = isSaved,
            isOfflineReady = isOfflineReady
        )
    }

    companion object {
        private val accentPalette = listOf(
            0xFF3A5A78L,
            0xFF3E6B5EL,
            0xFF6B5344L,
            0xFF6D4C6BL,
            0xFF8A4B2AL,
            0xFF2B4C6FL
        )
    }
}
