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
    @Query("SELECT * FROM feeds ORDER BY title ASC")
    fun observeAll(): Flow<List<FeedSourceEntity>>

    @Query("SELECT * FROM feeds")
    suspend fun getAll(): List<FeedSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FeedSourceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FeedSourceEntity)

    @Query("UPDATE feeds SET lastSyncedAt = :timestamp WHERE id = :feedId")
    suspend fun updateSyncedAt(feedId: String, timestamp: Long)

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
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM articles ORDER BY publishedAt DESC")
    fun observeAll(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ArticleEntity?>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ArticleEntity?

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

    @Query("UPDATE articles SET isRead = 1 WHERE storyClusterId = :clusterId")
    suspend fun markClusterRead(clusterId: String)

    @Query("UPDATE articles SET isRead = 1 WHERE folderId = :folderId")
    suspend fun markFolderRead(folderId: String)

    @Query("UPDATE articles SET translationsHiEncoded = :encoded WHERE id = :id")
    suspend fun updateTranslations(id: String, encoded: String)
}
