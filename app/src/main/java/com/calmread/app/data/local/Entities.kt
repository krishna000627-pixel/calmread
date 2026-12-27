package com.calmread.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconEmoji: String,
    val accentHex: Long
)

@Entity(tableName = "feeds")
data class FeedSourceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val url: String,
    val folderId: String,
    val siteUrl: String,
    val lastSyncedAt: Long,
    val badgeColorHex: Long,
    val isEnabled: Boolean = true,
    val isResearchSource: Boolean = false,
    val lastError: String? = null
)

@Entity(tableName = "story_clusters")
data class StoryClusterEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val categoryTag: String,
    val folderId: String,
    val accentHex: Long,
    val updatedAt: Long
)

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: String,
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
    val tagsJoined: String,
    val folderId: String,
    val quickTakeJoined: String,
    val paragraphsEncoded: String,
    val translationsHiEncoded: String,
    val coverPaletteHex: Long,
    val isRead: Boolean,
    val isSaved: Boolean,
    val isOfflineReady: Boolean,
    val isResearchPaper: Boolean = false,
    val scrollIndex: Int = 0,
    val scrollOffset: Int = 0,
    val readProgress: Float = 0f
)

@Entity(tableName = "highlights")
data class HighlightEntity(
    @PrimaryKey val id: String,
    val articleId: String,
    val articleTitle: String,
    val sourceName: String,
    val paragraphIndex: Int,
    val quoteText: String,
    val note: String,
    val createdAt: Long
)
