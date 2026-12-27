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
    val url: String,
    val folderId: String,
    val siteUrl: String,
    val lastSyncedAt: Long,
    val badgeColorHex: Long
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
    val isOfflineReady: Boolean
)
