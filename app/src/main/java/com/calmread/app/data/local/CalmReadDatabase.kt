package com.calmread.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FolderEntity::class,
        FeedSourceEntity::class,
        StoryClusterEntity::class,
        ArticleEntity::class,
        HighlightEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CalmReadDatabase : RoomDatabase() {
    abstract fun folderDao(): FolderDao
    abstract fun feedDao(): FeedDao
    abstract fun storyClusterDao(): StoryClusterDao
    abstract fun articleDao(): ArticleDao
    abstract fun highlightDao(): HighlightDao

    companion object {
        @Volatile
        private var INSTANCE: CalmReadDatabase? = null

        fun getInstance(context: Context): CalmReadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalmReadDatabase::class.java,
                    "calmread.db"
                ).fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
