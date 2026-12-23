package io.github.bonfiglioalessio.openlauncher.data.category

/**
 * Category a Home folder belongs to, inferred from its name.
 *
 * [AppFolderOrganizer] names every folder it creates after [AppCategory.displayName], so the
 * folder called "Messengers" is the [AppCategory.MESSENGERS] folder. Earlier builds used the
 * Russian [AppCategory.legacyNames] and the user may rename a folder, so both are matched.
 * Comparison is case-insensitive and ignores surrounding spaces. Returns null for any other
 * name (a hand-made folder such as "Work"), so callers can fall back to another icon.
 */
fun categoryForFolderName(folderName: String): AppCategory? {
    val key = folderName.trim().lowercase()
    if (key.isEmpty()) return null
    return AppCategory.entries.firstOrNull { category ->
        category.displayName.trim().lowercase() == key ||
            category.legacyNames.any { it.trim().lowercase() == key }
    }
}
