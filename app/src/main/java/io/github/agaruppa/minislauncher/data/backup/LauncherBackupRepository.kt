package io.github.agaruppa.minislauncher.data.backup

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.agaruppa.minislauncher.data.db.FavoriteDao
import io.github.agaruppa.minislauncher.data.db.FolderDao
import io.github.agaruppa.minislauncher.data.db.HomeShortcutDao
import io.github.agaruppa.minislauncher.data.db.TodoTaskDao
import io.github.agaruppa.minislauncher.data.repository.AppRepository
import io.github.agaruppa.minislauncher.data.repository.HomeFolderRepository
import io.github.agaruppa.minislauncher.data.repository.PrefsRepository
import io.github.agaruppa.minislauncher.util.AppLocale
import io.github.agaruppa.minislauncher.util.AppLogger
import io.github.agaruppa.minislauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.agaruppa.minislauncher.util.IconPackManager
import io.github.agaruppa.minislauncher.util.customFontFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

sealed interface BackupReadResult {
    data class Valid(val backup: LauncherBackup) : BackupReadResult
    data object NotABackup : BackupReadResult
    data object NewerVersion : BackupReadResult
    data object ReadFailed : BackupReadResult
}

/**
 * Writes and reads backup files through the system file picker (Storage Access Framework):
 * no storage permission and no network. Search history, notifications and Private Space apps
 * are never part of a backup. Widgets are listed by package only: their ids belong to the
 * device, so import keeps the list in the file and leaves the current widgets alone.
 */
@Singleton
class LauncherBackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val prefsRepository: PrefsRepository,
    private val favoriteDao: FavoriteDao,
    private val folderDao: FolderDao,
    private val homeShortcutDao: HomeShortcutDao,
    private val todoTaskDao: TodoTaskDao,
    private val homeFolderRepository: HomeFolderRepository,
    private val appRepository: AppRepository,
) {
    suspend fun export(uri: Uri, includeTodos: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val profiles = appRepository.profileSerials()
            val backup = LauncherBackup(
                appVersion = runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }.getOrNull(),
                language = AppLocale.selectedTag(context),
                settings = exportSettings(prefsRepository.snapshot(), profiles),
                home = exportHome(
                    favorites = favoriteDao.getAllFavoritesOnce(),
                    folders = folderDao.getAllFoldersOnce(),
                    folderApps = folderDao.getAllFolderAppsOnce(),
                    profiles = profiles,
                ),
                todos = if (includeTodos) exportTodos(todoTaskDao.getAllOnce()) else null,
                shortcuts = exportShortcuts(homeShortcutDao.getAllOnce(), profiles),
                fontFile = readFontForBackup(context),
            )
            var bytes = encodeLauncherBackup(backup).toByteArray(Charsets.UTF_8)
            // The font file must never push the backup over the size import accepts: drop it, keep the names.
            if (bytes.size > MAX_BACKUP_BYTES && backup.fontFile != null) {
                bytes = encodeLauncherBackup(backup.copy(fontFile = null)).toByteArray(Charsets.UTF_8)
            }
            val stream = context.contentResolver.openOutputStream(uri, "wt")
                ?: error("No output stream for the picked file")
            stream.use { it.write(bytes) }
        }.onFailure { AppLogger.w(TAG, "Backup export failed", it) }.isSuccess
    }

    suspend fun read(uri: Uri): BackupReadResult = withContext(Dispatchers.IO) {
        val text = runCatching { readCapped(uri) }
            .onFailure { AppLogger.w(TAG, "Backup read failed", it) }
            .getOrNull()
            ?: return@withContext BackupReadResult.ReadFailed
        when (val decoded = decodeLauncherBackup(text)) {
            is BackupDecodeResult.Success -> BackupReadResult.Valid(decoded.backup)
            BackupDecodeResult.NotABackup -> BackupReadResult.NotABackup
            BackupDecodeResult.NewerVersion -> BackupReadResult.NewerVersion
        }
    }

    /**
     * Replaces the current setup with [backup]. Everything is validated against this install
     * before the first write; the caller applies [RestorePlan.language], which needs the activity.
     */
    suspend fun restore(backup: LauncherBackup, folderFallbackName: String): RestorePlan =
        withContext(Dispatchers.IO) {
            val installed = appRepository.getAppList()
                .filterNot { it.isPrivateSpace }
                .associateBy { it.appKey }
            val iconPacks = IconPackManager.queryInstalledIconPacks(context.packageManager)
                .mapTo(HashSet()) { it.packageName }
            // The font file of the backup is validated before anything else is written.
            val pendingFont = backup.fontFile?.let { validateFontData(it) }
            val target = RestoreTarget(
                profiles = appRepository.profileSerials(),
                installedApps = installed,
                isIconPackAvailable = { it == BUILTIN_OUTLINE_ICON_PACK || it in iconPacks },
                hasCustomFont = pendingFont != null || customFontFile(context).exists(),
                availableLanguages = AppLocale.availableTags(context).toSet() + AppLocale.SYSTEM,
                folderFallbackName = folderFallbackName,
            )
            val plan = planRestore(backup, target)
            // Promote the restored font before DataStore emits UI_FONT/CLOCK_FONT_PRESET
            // so collectors immediately load the restored file instead of a stale one.
            pendingFont?.let { temp -> promoteFont(temp) }
            prefsRepository.replaceValues(RESTORED_PREF_KEYS, plan.prefValues)
            homeFolderRepository.replaceHomeLayout(plan.favorites, plan.folders, plan.shortcuts)
            plan.todos?.let { todoTaskDao.replaceAll(it) }
            runCatching {
                io.github.agaruppa.minislauncher.theme.ThemeExportContract.notifyFontChanged(
                    context.contentResolver,
                )
            }
            plan
        }

    /** The imported font file as base64, or null when this install has none or it is too big to carry. */
    private fun readFontForBackup(context: Context): String? = runCatching {
        val file = customFontFile(context)
        if (!file.isFile) return@runCatching null
        val length = file.length()
        if (length <= 0L || length > MAX_BACKUP_FONT_BYTES) return@runCatching null
        Base64.getEncoder().encodeToString(file.readBytes())
    }.onFailure { AppLogger.w(TAG, "Backup font read failed", it) }.getOrNull()

    /** Writes the decoded font to a temp file and proves Android can load it; null when it cannot. */
    private fun validateFontData(base64: String): File? {
        var temp: File? = null
        return runCatching {
            val bytes = Base64.getMimeDecoder().decode(base64)
            if (bytes.isEmpty() || bytes.size > MAX_BACKUP_FONT_BYTES) return@runCatching null
            val candidate = File(context.filesDir, "${customFontFile(context).name}.restore")
            temp = candidate
            candidate.outputStream().use { it.write(bytes) }
            Typeface.createFromFile(candidate).style
            candidate.takeIf { it.length() > 0L } ?: run {
                candidate.delete()
                null
            }
        }.onFailure {
            temp?.delete()
            AppLogger.w(TAG, "Backup font is not usable", it)
        }.getOrNull()
    }

    private fun promoteFont(temp: File) {
        val target = customFontFile(context)
        runCatching {
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        }.onFailure { AppLogger.w(TAG, "Backup font could not be stored", it) }
        temp.delete()
    }

    private fun readCapped(uri: Uri): String {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("No input stream for the picked file")
        return input.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                out.write(buffer, 0, read)
                // Not a backup: refuse it before it can take a lot of memory.
                if (out.size() > MAX_BACKUP_BYTES) return ""
            }
            out.toString(Charsets.UTF_8.name())
        }
    }

    private companion object {
        const val TAG = "LauncherBackup"
    }
}
