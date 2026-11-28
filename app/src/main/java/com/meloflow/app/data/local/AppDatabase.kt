package com.meloflow.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        InteractionEntity::class,
        MediaItemEntity::class,
        FavoriteEntity::class,
        WatchHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        SearchHistoryEntity::class,
        DownloadEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun interactionDao(): InteractionDao
    abstract fun libraryDao(): LibraryDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun downloadDao(): DownloadDao
}
