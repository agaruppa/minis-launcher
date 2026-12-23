package io.github.agaruppa.minislauncher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.agaruppa.minislauncher.data.model.FavoriteApp
import io.github.agaruppa.minislauncher.data.model.FolderApp
import io.github.agaruppa.minislauncher.data.model.HomeFolder
import io.github.agaruppa.minislauncher.data.model.HomeShortcut
import io.github.agaruppa.minislauncher.data.model.SearchHistoryEntry
import io.github.agaruppa.minislauncher.data.model.TodoTask

@Database(
    entities = [
        FavoriteApp::class,
        SearchHistoryEntry::class,
        TodoTask::class,
        HomeFolder::class,
        FolderApp::class,
        HomeShortcut::class,
    ],
    version = 9,
    exportSchema = false,
)
abstract class OpenLauncherDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun todoTaskDao(): TodoTaskDao
    abstract fun folderDao(): FolderDao
    abstract fun homeShortcutDao(): HomeShortcutDao
}
