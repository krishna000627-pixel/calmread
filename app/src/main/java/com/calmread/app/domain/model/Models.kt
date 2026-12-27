package com.calmread.app.domain.model

enum class FeedLayout(val label: String) {
    CARD("Card"),
    MAGAZINE("Magazine"),
    LIST("List")
}

enum class SortRule(val label: String) {
    TIMELINE("Story Timelines"),
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    UNREAD_FIRST("Unread First")
}

enum class StartScreen(val label: String, val route: String) {
    TODAY("Today", "home"),
    STORIES("Stories", "stories"),
    FOLDERS("Folders", "folders"),
    SAVED("Saved", "saved")
}

enum class ReaderThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Matches device"),
    LIGHT("Paper", "Warm daylight"),
    SEPIA("Sepia", "Archival cream"),
    DARK("Night", "Low-strain slate"),
    E_INK("E-Ink", "Crisp monochrome")
}

enum class ReaderFont(val label: String) {
    SERIF("Editorial Serif"),
    SANS("Clean Sans"),
    MONO("Typewriter Mono")
}

enum class TranslationDirection(val label: String, val shortLabel: String, val sourceCode: String, val targetCode: String) {
    EN_TO_HI("English → Hindi", "EN → HI", "en", "hi"),
    HI_TO_EN("Hindi → English", "HI → EN", "hi", "en")
}

data class UserPreferences(
    val feedLayout: FeedLayout = FeedLayout.CARD,
    val sortRule: SortRule = SortRule.TIMELINE,
    val startScreen: StartScreen = StartScreen.TODAY,
    val readerTheme: ReaderThemeMode = ReaderThemeMode.LIGHT,
    val readerFont: ReaderFont = ReaderFont.SERIF,
    val fontSizeSp: Float = 18f,
    val lineHeightMultiplier: Float = 1.65f,
    val marginHorizontalDp: Float = 22f,
    val tapToTranslateEnabled: Boolean = true,
    val translationDirection: TranslationDirection = TranslationDirection.EN_TO_HI,
    val showQuickTakeHints: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoPruneDays: Int = 14,
    val pinnedFolderId: String? = null
)

data class Folder(
    val id: String,
    val name: String,
    val iconEmoji: String,
    val accentHex: Long,
    val feedCount: Int = 0,
    val activeFeedCount: Int = 0,
    val unreadCount: Int = 0
)

data class FeedSource(
    val id: String,
    val title: String,
    val description: String = "",
    val url: String,
    val folderId: String,
    val siteUrl: String = "",
    val lastSyncedAt: Long = 0L,
    val badgeColorHex: Long = 0xFF3A5A6BL,
    val isEnabled: Boolean = true,
    val isResearchSource: Boolean = false,
    val lastError: String? = null,
    val articleCount: Int = 0
)

data class ParagraphBlock(
    val index: Int,
    val text: String,
    val cachedTranslationHi: String? = null
)

data class Article(
    val id: String,
    val storyClusterId: String?,
    val feedId: String,
    val sourceName: String,
    val sourceAccentHex: Long,
    val title: String,
    val titleHi: String?,
    val subtitle: String,
    val author: String,
    val url: String,
    val imageUrl: String? = null,
    val publishedAt: Long,
    val readingMinutes: Int,
    val tags: List<String>,
    val folderId: String,
    val quickTakeBullets: List<String>,
    val paragraphs: List<ParagraphBlock>,
    val coverPaletteHex: Long,
    val isRead: Boolean = false,
    val isSaved: Boolean = false,
    val isOfflineReady: Boolean = true,
    val isResearchPaper: Boolean = false,
    val scrollIndex: Int = 0,
    val scrollOffset: Int = 0,
    val readProgress: Float = 0f
)

data class Highlight(
    val id: String,
    val articleId: String,
    val articleTitle: String,
    val sourceName: String,
    val paragraphIndex: Int,
    val quoteText: String,
    val note: String,
    val createdAt: Long
)

data class StoryCluster(
    val id: String,
    val title: String,
    val summary: String,
    val categoryTag: String,
    val folderId: String,
    val accentHex: Long,
    val updatedAt: Long,
    val articles: List<Article>
) {
    val sourceCount: Int get() = articles.map { it.sourceName }.distinct().size
    val unreadCount: Int get() = articles.count { !it.isRead }
    val leadArticle: Article? get() = articles.maxByOrNull { it.publishedAt }
    val chronologicalArticles: List<Article> get() = articles.sortedBy { it.publishedAt }
}

sealed interface FeedItem {
    val stableKey: String
    val sortTimestamp: Long
    val hasUnread: Boolean

    data class StoryCard(val cluster: StoryCluster) : FeedItem {
        override val stableKey: String = "story_${cluster.id}"
        override val sortTimestamp: Long = cluster.updatedAt
        override val hasUnread: Boolean = cluster.unreadCount > 0
    }

    data class SingleArticle(val article: Article) : FeedItem {
        override val stableKey: String = "article_${article.id}"
        override val sortTimestamp: Long = article.publishedAt
        override val hasUnread: Boolean = !article.isRead
    }
}
