package io.github.bonfiglioalessio.openlauncher.data.category

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.data.db.FavoriteDao
import io.github.bonfiglioalessio.openlauncher.data.db.FolderDao
import io.github.bonfiglioalessio.openlauncher.data.db.OpenLauncherDatabase
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderApp
import io.github.bonfiglioalessio.openlauncher.data.model.HomeFolder
import io.github.bonfiglioalessio.openlauncher.data.model.normalizeFolderName
import javax.inject.Inject
import javax.inject.Singleton

/** Result of one [AppFolderOrganizer.organize] pass. */
data class OrganizeResult(
    val foldersCreated: Int,
    val foldersReused: Int,
    val appsAdded: Int,
    val appsSkipped: Int,
)

/**
 * Sorts every installed launcher app into a folder named after its [AppCategory].
 *
 * Idempotent: folders are matched by name, apps already present in a folder are not added
 * again, and nothing is ever removed from a folder. Launcher itself is never filed.
 */
@Singleton
class AppFolderOrganizer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: OpenLauncherDatabase,
    private val folderDao: FolderDao,
    private val favoriteDao: FavoriteDao,
) {
    suspend fun organize(apps: List<AppInfo>): OrganizeResult = organize(apps) { pkg, label ->
        AppCategoryClassifier.classify(pkg, label)
    }

    internal suspend fun organize(
        apps: List<AppInfo>,
        classify: (String, String) -> AppCategory,
    ): OrganizeResult {
        val selfPackage = runCatching { context.packageName }.getOrNull()
        val candidates = apps.asSequence()
            .filterNot { it.isPrivateSpace || it.isProfilePaused }
            .filter { it.packageName.isNotBlank() }
            .filter { selfPackage == null || it.packageName != selfPackage }
            .distinctBy { it.appKey }
            .toList()
        if (candidates.isEmpty()) {
            return OrganizeResult(0, 0, 0, 0)
        }

        val grouped = LinkedHashMap<AppCategory, MutableList<AppInfo>>()
        for (app in candidates) {
            val category = runCatching { classify(app.packageName, app.appLabel) }
                .getOrDefault(AppCategory.OTHER)
            grouped.getOrPut(category) { ArrayList() }.add(app)
        }

        var created = 0
        var reused = 0
        var added = 0
        var skipped = 0

        database.withTransaction {
            val existingFolders = folderDao.getAllFoldersOnce()
            val foldersByName = HashMap<String, HomeFolder>()
            existingFolders.forEach { foldersByName.putIfAbsent(it.name.trim().lowercase(), it) }
            renameLegacyFolders(foldersByName)
            var nextPosition = maxOf(
                existingFolders.maxOfOrNull { it.position } ?: -1,
                favoriteDao.maxFavoritePosition() ?: -1,
                database.homeShortcutDao().maxPosition() ?: -1,
            ) + 1

            for (category in AppCategory.entries) {
                val categoryApps = grouped[category] ?: continue
                if (categoryApps.isEmpty()) continue

                val folderName = normalizeFolderName(category.displayName, category.displayName)
                val folder = foldersByName[folderName.lowercase()]
                val folderId: Long
                if (folder != null) {
                    folderId = folder.id
                    reused += 1
                } else {
                    folderId = folderDao.insertFolder(
                        HomeFolder(name = folderName, position = nextPosition),
                    )
                    nextPosition += 1
                    foldersByName[folderName.lowercase()] = HomeFolder(
                        id = folderId,
                        name = folderName,
                        position = nextPosition - 1,
                    )
                    created += 1
                }

                val existing = folderDao.getAppsForFolder(folderId)
                val presentKeys = existing.mapTo(HashSet()) { it.appKey }
                var nextFolderPos = (existing.maxOfOrNull { it.position } ?: -1) + 1

                val toInsert = ArrayList<FolderApp>()
                for (app in categoryApps) {
                    val key = app.appKey
                    if (!presentKeys.add(key)) {
                        skipped += 1
                        continue
                    }
                    toInsert.add(
                        FolderApp(
                            folderId = folderId,
                            position = nextFolderPos,
                            packageName = app.packageName,
                            activityClassName = app.activityClassName,
                            displayName = app.appLabel,
                            userHandleString = app.userSerialNumber.toString(),
                        ),
                    )
                    nextFolderPos += 1
                }

                if (toInsert.isNotEmpty()) {
                    folderDao.upsertFolderApps(toInsert)
                    toInsert.forEach { row ->
                        favoriteDao.deleteByPackageAndUser(row.packageName, row.userHandleString)
                    }
                    added += toInsert.size
                }
            }
        }

        return OrganizeResult(
            foldersCreated = created,
            foldersReused = reused,
            appsAdded = added,
            appsSkipped = skipped,
        )
    }

    /**
     * Renames folders created by earlier builds under a legacy (Russian) category name to the
     * current English [AppCategory.displayName], keeping their apps. Runs inside the transaction;
     * a legacy folder is only renamed when no folder with the new name exists yet.
     */
    private suspend fun renameLegacyFolders(foldersByName: MutableMap<String, HomeFolder>) {
        for (category in AppCategory.entries) {
            if (category.legacyNames.isEmpty()) continue
            val targetName = normalizeFolderName(category.displayName, category.displayName)
            if (foldersByName.containsKey(targetName.lowercase())) continue
            val legacyKey = category.legacyNames
                .asSequence()
                .map { normalizeFolderName(it, it).lowercase() }
                .firstOrNull { foldersByName.containsKey(it) }
                ?: continue
            val legacyFolder = foldersByName[legacyKey] ?: continue
            folderDao.updateFolderName(legacyFolder.id, targetName)
            foldersByName[targetName.lowercase()] = legacyFolder.copy(name = targetName)
        }
    }
}
