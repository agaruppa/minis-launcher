package io.github.agaruppa.minislauncher.util

import android.content.Context

/**
 * What the launcher knew about the icon pack the last time it resolved one.
 *
 * Home used to start from "no pack" and only then read the setting, so the very first frame after
 * a cold start (or a new ViewModel) drew the system's coloured icons and the pack replaced them a
 * moment later — the flash the owner saw. This value is kept in plain SharedPreferences so it can
 * be read synchronously, before the first composition.
 */
sealed interface IconPackStartup {
    /** Nothing was ever stored (fresh install): the pack still has to be resolved. */
    data object Unknown : IconPackStartup

    /** The owner picked no pack, so the system icons are the right answer from the first frame. */
    data object NoPack : IconPackStartup

    /** The pack that was drawn last: the first frame may use it without waiting. */
    data class Pack(val packageName: String) : IconPackStartup
}

/** The stored form of "no pack" is the empty string; an absent key means "never stored". */
internal fun parseIconPackStartup(raw: String?): IconPackStartup {
    val value = raw?.trim() ?: return IconPackStartup.Unknown
    return if (value.isEmpty()) IconPackStartup.NoPack else IconPackStartup.Pack(value)
}

/** Stored form of a resolved pack package: no pack becomes the empty string. */
internal fun iconPackStartupValue(packageName: String?): String =
    packageName?.trim()?.takeIf { it.isNotEmpty() } ?: ""

/**
 * The pack Home draws its very first frame with: the one already in memory when the process has
 * resolved it, otherwise the one cached from the last run. Never a default — the coloured system
 * icons are only used when the owner really has no pack.
 */
internal fun homeStartupIconPack(inMemory: String?, startup: IconPackStartup): String? =
    inMemory ?: (startup as? IconPackStartup.Pack)?.packageName

/**
 * Whether Home may draw its icons yet.
 *
 * With the prefs loaded the pack in memory has to be exactly the one the owner picked, so a pack
 * that is still being loaded shows nothing instead of the previous (or system) icons. Before the
 * prefs arrive the synchronous cache decides: a pack it names is not in memory yet, so Home waits.
 */
internal fun homeIconsReady(
    prefsReady: Boolean,
    prefsPack: String?,
    packInMemory: String?,
    startup: IconPackStartup,
): Boolean = when {
    prefsReady -> packInMemory == prefsPack
    else -> packInMemory != null || startup !is IconPackStartup.Pack
}

/** Synchronous store of the last resolved icon pack, read before the first frame. */
object IconPackStartupStore {
    private const val PREFS_NAME = "minis_icon_pack_startup"
    private const val KEY_PACKAGE = "icon_pack_package"

    fun read(context: Context): IconPackStartup = runCatching {
        parseIconPackStartup(prefs(context).getString(KEY_PACKAGE, null))
    }.getOrDefault(IconPackStartup.Unknown)

    /** [packageName] null means the owner has no pack; the value is the one that took effect. */
    fun write(context: Context, packageName: String?) {
        runCatching {
            prefs(context).edit().putString(KEY_PACKAGE, iconPackStartupValue(packageName)).apply()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
