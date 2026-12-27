package com.calmread.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT COUNT(*) FROM folders")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FeedDao {
    @Query("SELECT * FROM feeds ORDER BY folderId ASC, title ASC")
    fun observeAll(): Flow<List<FeedSourceEntity>>

    @Query("SELECT * FROM feeds")
    suspend fun getAll(): List<FeedSourceEntity>

    @Query("SELECT * FROM feeds WHERE isEnabled = 1")
    suspend fun getEnabled(): List<FeedSourceEntity>

    @Query("SELECT id FROM feeds WHERE isEnabled = 1")
    fun observeEnabledIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<FeedSourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FeedSourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FeedSourceEntity)

    @Query("UPDATE feeds SET isEnabled = :enabled WHERE id = :feedId")
    suspend fun setEnabled(feedId: String, enabled: Boolean)

    @Query("UPDATE feeds SET isEnabled = :enabled WHERE folderId = :folderId")
    suspend fun setFolderEnabled(folderId: String, enabled: Boolean)

    @Query("UPDATE feeds SET lastSyncedAt = :timestamp, lastError = NULL WHERE id = :feedId")
    suspend fun markSyncSuccess(feedId: String, timestamp: Long)

    @Query("UPDATE feeds SET lastError = :error WHERE id = :feedId")
    suspend fun markSyncError(feedId: String, error: String)

    @Query("DELETE FROM feeds WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface StoryClusterDao {
    @Query("SELECT * FROM story_clusters ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<StoryClusterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<StoryClusterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: StoryClusterEntity)

    @Query("DELETE FROM story_clusters")
    suspend fun clearAll()
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY publishedAt DESC")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ArticleEntity?>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ArticleEntity?

    @Query("SELECT * FROM articles ORDER BY publishedAt DESC LIMIT 120")
    suspend fun getRecent(): List<ArticleEntity>

    @Query("SELECT COUNT(*) FROM articles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<ArticleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ArticleEntity>)

    @Query("UPDATE articles SET isRead = :isRead WHERE id = :id")
    suspend fun setRead(id: String, isRead: Boolean)

    @Query("UPDATE articles SET isSaved = :isSaved WHERE id = :id")
    suspend fun setSaved(id: String, isSaved: Boolean)

    @Query("UPDATE articles SET storyClusterId = :clusterId WHERE id = :id")
    suspend fun setClusterId(id: String, clusterId: String?)

    @Query("UPDATE articles SET isRead = 1 WHERE storyClusterId = :clusterId")
    suspend fun markClusterRead(clusterId: String)

    @Query("UPDATE articles SET isRead = 1 WHERE folderId = :folderId")
    suspend fun markFolderRead(folderId: String)

    @Query("UPDATE articles SET translationsHiEncoded = :encoded WHERE id = :id")
    suspend fun updateTranslations(id: String, encoded: String)

    @Query("UPDATE articles SET scrollIndex = :index, scrollOffset = :offset, readProgress = :progress WHERE id = :id")
    suspend fun saveScrollProgress(id: String, index: Int, offset: Int, progress: Float)

    @Query("DELETE FROM articles WHERE isSaved = 0 AND publishedAt < :cutoffMs AND id NOT IN (SELECT articleId FROM highlights)")
    suspend fun pruneOlderThan(cutoffMs: Long): Int

    @Query("DELETE FROM articles WHERE url LIKE '%example.com%' AND isSaved = 0")
    suspend fun removeLegacyMockArticles()
}

@Dao
interface HighlightDao {
    @Query("SELECT * FROM highlights ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE articleId = :articleId ORDER BY paragraphIndex ASC")
    fun observeForArticle(articleId: String): Flow<List<HighlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: HighlightEntity)

    @Query("UPDATE highlights SET note = :note WHERE id = :id")
    suspend fun updateNote(id: String, note: String)

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteById(id: String)
}
