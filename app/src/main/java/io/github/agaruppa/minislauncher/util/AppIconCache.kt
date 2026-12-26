package io.github.agaruppa.minislauncher.util

import android.content.ComponentCallbacks2
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import io.github.agaruppa.minislauncher.data.category.AppCategory
import io.github.agaruppa.minislauncher.data.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.yield

internal fun iconBitmapSizeKb(bitmap: ImageBitmap): Int {
    val bytes = runCatching { bitmap.asAndroidBitmap().allocationByteCount }
        .getOrElse { bitmap.width * bitmap.height * 4 }
    return maxOf(1, (bytes + 1023) / 1024)
}

internal fun shouldContinuePrewarm(
    currentSizeKb: Int,
    incomingSizeKb: Int = 0,
    budgetKb: Int = AppIconCache.PREWARM_BUDGET_KB,
): Boolean = if (incomingSizeKb <= 0) {
    currentSizeKb < budgetKb
} else {
    currentSizeKb + incomingSizeKb <= budgetKb
}

/**
 * How much of the icon cache may stay in memory after a [AppIconCache.trimMemory] call for the
 * given [android.content.ComponentCallbacks2] level. A pure function so the policy is unit-testable.
 *
 * The old policy wiped the cache to zero on TRIM_MEMORY_RUNNING_LOW (10) — a level Android sends
 * while the launcher is still the foreground app — so every return to Home re-decoded every icon.
 */
internal fun cacheLimitKbAfterTrim(level: Int, maxSizeKb: Int = AppIconCache.MAX_SIZE_KB): Int = when {
    // COMPLETE / MODERATE: the process is a background candidate, drop everything.
    level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> 0
    // BACKGROUND (40): the launcher left the screen, keep a warm core for the return.
    level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> (maxSizeKb * 40) / 100
    // UI_HIDDEN (20): Home is not visible any more, keep a bit more than half.
    level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> (maxSizeKb * 55) / 100
    // RUNNING_CRITICAL (15): the system is really short, keep only a quarter.
    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> (maxSizeKb * 25) / 100
    // RUNNING_LOW (10): still running, trim gently instead of wiping the whole cache.
    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> (maxSizeKb * 50) / 100
    // RUNNING_MODERATE (5): a light trim, half the cache.
    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> (maxSizeKb * 50) / 100
    else -> maxSizeKb
}

/**
 * Process-wide byte-bounded LRU cache for rasterized app icon bitmaps (capped at 8 MB).
 * Keyed by "packageName|userSerialNumber|sizePx" so Personal and Work/Private profiles never collide.
 */
object AppIconCache {
    internal const val MAX_SIZE_KB = 8192 // 8 MB
    // Keep 20% headroom so background prewarm never evicts already-warmed Home favorites on large app lists.
    internal const val PREWARM_BUDGET_KB = (MAX_SIZE_KB * 80) / 100

    @Volatile
    private var activeIconPack: LoadedIconPack? = null

    @Volatile
    private var builtInOutlineEnabled: Boolean = false

    private val packGenerationCounter = java.util.concurrent.atomic.AtomicInteger(0)
    private val packGeneration: Int get() = packGenerationCounter.get()

    private val cache = object : LruCache<String, ImageBitmap>(MAX_SIZE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = iconBitmapSizeKb(value)
    }

    fun setActiveIconPack(pack: LoadedIconPack?) {
        if (builtInOutlineEnabled || activeIconPack?.packageName != pack?.packageName) {
            builtInOutlineEnabled = false
            activeIconPack = pack
            packGenerationCounter.incrementAndGet()
            cache.evictAll()
        }
    }

    fun setBuiltInOutlineMode() {
        if (!builtInOutlineEnabled || activeIconPack != null) {
            builtInOutlineEnabled = true
            activeIconPack = null
            packGenerationCounter.incrementAndGet()
            cache.evictAll()
        }
    }

    fun activeIconPackPackage(): String? =
        if (builtInOutlineEnabled) BUILTIN_OUTLINE_ICON_PACK else activeIconPack?.packageName

    /**
     * Synchronous folder-category glyph when it is already rendered, so a folder row that enters
     * composition draws its real icon at once instead of the coloured stand-in it used to show
     * for a frame.
     */
    fun peekCategoryIcon(category: AppCategory, sizePx: Int): ImageBitmap? =
        cache["category|${category.name}|${activeIconPackPackage()}|$sizePx"]

    /** Synchronous folder-name outline glyph when it is already rendered. */
    fun peekFolderOutlineGlyph(folderName: String, sizePx: Int): ImageBitmap? {
        val glyph = CategoryIconPack.outlineGlyphForFolderName(folderName) ?: return null
        return cache["foldername|${glyph.name}|${activeIconPackPackage()}|$sizePx"]
    }

    /**
     * The monochrome verdict for the active pack when it is already known, null while it still
     * has to be sampled from the pack's drawables.
     */
    fun peekPackMonochrome(): Boolean? = when {
        builtInOutlineEnabled -> true
        else -> activeIconPackPackage()?.let { monochromePacks[it] }
    }

    /**
     * Renders the built-in outline glyph for a folder category right now. It needs no pack
     * resources, so the very first frame can draw the real glyph; null for any other pack.
     */
    fun renderCategoryIconNow(category: AppCategory, sizePx: Int): ImageBitmap? {
        if (!builtInOutlineEnabled) return null
        val cacheKey = "category|${category.name}|${activeIconPackPackage()}|$sizePx"
        cache[cacheKey]?.let { return it }
        val startGen = packGeneration
        val rendered = runCatching {
            CategoryIconPack.outlineGlyph(category)?.let { renderOutlineGlyphBitmap(it, sizePx).asImageBitmap() }
        }.getOrNull() ?: return null
        if (packGeneration == startGen) cache.put(cacheKey, rendered)
        return rendered
    }

    /** Same for a folder whose name is not a category, when the built-in outline pack is active. */
    fun renderFolderOutlineNow(folderName: String, sizePx: Int): ImageBitmap? {
        if (!builtInOutlineEnabled) return null
        val glyph = CategoryIconPack.outlineGlyphForFolderName(folderName) ?: return null
        val cacheKey = "foldername|${glyph.name}|${activeIconPackPackage()}|$sizePx"
        cache[cacheKey]?.let { return it }
        val startGen = packGeneration
        val rendered = runCatching {
            renderOutlineGlyphBitmap(glyph, sizePx).asImageBitmap()
        }.getOrNull() ?: return null
        if (packGeneration == startGen) cache.put(cacheKey, rendered)
        return rendered
    }

    /** A picked icon gets its own entry, so switching back to the default needs no eviction. */
    private fun key(packageName: String, userSerialNumber: Long, sizePx: Int, iconOverrideId: String? = null): String =
        if (iconOverrideId == null) {
            "$packageName|$userSerialNumber|$sizePx"
        } else {
            "$packageName|$userSerialNumber|$sizePx|$iconOverrideId"
        }

    fun getIfCached(
        packageName: String,
        userSerialNumber: Long,
        sizePx: Int,
        iconOverrideId: String? = null,
    ): ImageBitmap? = cache[key(packageName, userSerialNumber, sizePx, iconOverrideId)]

    /**
     * Renders the icon the user picked. Returns null when it cannot be drawn (pack uninstalled,
     * drawable renamed), so the caller falls back to the default icon.
     */
    private fun renderOverride(
        override: AppIconOverride,
        launcherApps: LauncherApps,
        packageName: String,
        activityClassName: String?,
        userHandle: UserHandle,
        sizePx: Int,
        densityDpi: Int,
        packageManager: PackageManager?,
    ): ImageBitmap? = runCatching {
        when (override) {
            is AppIconOverride.Outline ->
                renderOutlineGlyphBitmap(override.glyph, sizePx).asImageBitmap()
            is AppIconOverride.Pack -> {
                val pm = packageManager ?: return@runCatching null
                IconPackManager.loadPackDrawable(pm, override.packPackage, override.drawableName, densityDpi)
                    ?.toBitmap(width = sizePx, height = sizePx)
                    ?.asImageBitmap()
            }
            AppIconOverride.Original -> {
                val activities = launcherApps.getActivityList(packageName, userHandle)
                val target = activities.firstOrNull {
                    activityClassName == null || it.componentName.className == activityClassName
                } ?: activities.firstOrNull() ?: return@runCatching null
                // With an icon pack AppIcon overlays its own profile badge.
                val usesPackBadge = builtInOutlineEnabled || activeIconPack != null
                (if (usesPackBadge) target.getIcon(densityDpi) else target.getBadgedIcon(densityDpi))
                    .toBitmap(width = sizePx, height = sizePx)
                    .asImageBitmap()
            }
        }
    }.getOrNull()

    private fun loadFromIconPack(
        packageName: String,
        activityClassName: String?,
        sizePx: Int,
        densityDpi: Int,
    ): ImageBitmap? {
        val pack = activeIconPack ?: return null
        val rawDrawable = pack.resolveDrawable(packageName, activityClassName, densityDpi) ?: return null
        // Profile badges are overlaid by AppIcon so every icon pack gets the same monochrome badge.
        return runCatching {
            rawDrawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
        }.getOrNull()
    }

    suspend fun loadIcon(
        launcherApps: LauncherApps,
        packageName: String,
        activityClassName: String?,
        userHandle: UserHandle,
        userSerialNumber: Long,
        sizePx: Int,
        densityDpi: Int,
        packageManager: PackageManager? = null,
        appLabel: String? = null,
        iconOverrideId: String? = null,
    ): ImageBitmap? {
        val override = AppIconOverride.parse(iconOverrideId)
        if (override != null) {
            val overrideKey = key(packageName, userSerialNumber, sizePx, override.id)
            cache[overrideKey]?.let { return it }
            val startGen = packGeneration
            val rendered = withContext(Dispatchers.IO) {
                renderOverride(
                    override = override,
                    launcherApps = launcherApps,
                    packageName = packageName,
                    activityClassName = activityClassName,
                    userHandle = userHandle,
                    sizePx = sizePx,
                    densityDpi = densityDpi,
                    packageManager = packageManager,
                )
            }
            if (rendered != null) {
                if (packGeneration == startGen) cache.put(overrideKey, rendered)
                return rendered
            }
        }

        val cacheKey = key(packageName, userSerialNumber, sizePx)
        cache[cacheKey]?.let { return it }

        val startGen = packGeneration
        val useOutline = builtInOutlineEnabled
        val bitmap = withContext(Dispatchers.IO) {
            if (useOutline) {
                renderBuiltInOutlineIcon(
                    packageName = packageName,
                    appLabel = appLabel,
                    fallbackDrawableProvider = {
                        try {
                            val activities = launcherApps.getActivityList(packageName, userHandle)
                            val target = activities.firstOrNull {
                                activityClassName == null || it.componentName.className == activityClassName
                            } ?: activities.firstOrNull()
                            target?.getIcon(densityDpi)
                        } catch (_: Exception) {
                            null
                        }
                    },
                    sizePx = sizePx,
                )
            } else {
                loadFromIconPack(
                    packageName = packageName,
                    activityClassName = activityClassName,
                    sizePx = sizePx,
                    densityDpi = densityDpi,
                ) ?: try {
                    val activities = launcherApps.getActivityList(packageName, userHandle)
                    val target = activities.firstOrNull {
                        activityClassName == null || it.componentName.className == activityClassName
                    } ?: activities.firstOrNull() ?: return@withContext null
                    (if (activeIconPack != null) target.getIcon(densityDpi) else target.getBadgedIcon(densityDpi))
                        .toBitmap(width = sizePx, height = sizePx)
                        .asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
        } ?: return null

        if (packGeneration == startGen) {
            cache.put(cacheKey, bitmap)
        }
        return bitmap
    }

    suspend fun prewarmAll(
        launcherApps: LauncherApps,
        apps: List<AppInfo>,
        sizePx: Int,
        densityDpi: Int,
        packageManager: PackageManager? = null,
    ) = withContext(Dispatchers.IO) {
        if (apps.isEmpty() || sizePx <= 0) return@withContext
        val startGen = packGeneration
        val useOutline = builtInOutlineEnabled
        // Apps with a picked icon are drawn on demand by AppIcon.
        val uncachedByUser = apps
            .filter { it.iconOverrideId == null && getIfCached(it.packageName, it.userSerialNumber, sizePx) == null }
            .groupBy { it.userHandle }

        prewarmLoop@ for ((userHandle, userApps) in uncachedByUser) {
            if (packGeneration != startGen || !shouldContinuePrewarm(cache.size())) break@prewarmLoop
            var exactMap: HashMap<Pair<String, String>, LauncherActivityInfo>? = null
            var pkgFallbackMap: HashMap<String, LauncherActivityInfo>? = null
            var ipcLoaded = false

            for (app in userApps) {
                if (packGeneration != startGen || !shouldContinuePrewarm(cache.size())) break@prewarmLoop
                val cacheKey = key(app.packageName, app.userSerialNumber, sizePx)
                if (cache[cacheKey] != null) continue

                if (useOutline) {
                    val directGlyph = resolveOutlineGlyph(app.packageName, app.systemLabel)
                    if (directGlyph != null) {
                        val rendered = renderBuiltInOutlineIcon(
                            packageName = app.packageName,
                            appLabel = app.systemLabel,
                            fallbackDrawableProvider = { null },
                            sizePx = sizePx,
                        )
                        if (rendered != null && packGeneration == startGen) {
                            if (!shouldContinuePrewarm(cache.size(), iconBitmapSizeKb(rendered))) {
                                break@prewarmLoop
                            }
                            cache.put(cacheKey, rendered)
                        }
                        yield()
                        continue
                    }
                } else {
                    val themed = loadFromIconPack(
                        packageName = app.packageName,
                        activityClassName = app.activityClassName,
                        sizePx = sizePx,
                        densityDpi = densityDpi,
                    )
                    if (themed != null) {
                        if (packGeneration == startGen) {
                            if (!shouldContinuePrewarm(cache.size(), iconBitmapSizeKb(themed))) {
                                break@prewarmLoop
                            }
                            cache.put(cacheKey, themed)
                        }
                        yield()
                        continue
                    }
                }

                if (!ipcLoaded) {
                    ipcLoaded = true
                    val activities = try {
                        launcherApps.getActivityList(null, userHandle)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    exactMap = HashMap(activities.size)
                    pkgFallbackMap = HashMap(activities.size)
                    for (activity in activities) {
                        val pkg = activity.componentName.packageName
                        exactMap[pkg to activity.componentName.className] = activity
                        pkgFallbackMap.putIfAbsent(pkg, activity)
                    }
                }

                val target = app.activityClassName?.let { exactMap?.get(app.packageName to it) }
                    ?: pkgFallbackMap?.get(app.packageName)
                    ?: continue
                try {
                    val bitmap = if (useOutline) {
                        renderBuiltInOutlineIcon(
                            packageName = app.packageName,
                            appLabel = app.systemLabel,
                            fallbackDrawableProvider = { target.getIcon(densityDpi) },
                            sizePx = sizePx,
                        )
                    } else {
                        (if (activeIconPack != null) target.getIcon(densityDpi) else target.getBadgedIcon(densityDpi))
                            .toBitmap(width = sizePx, height = sizePx)
                            .asImageBitmap()
                    }
                    if (bitmap != null && packGeneration == startGen) {
                        if (!shouldContinuePrewarm(cache.size(), iconBitmapSizeKb(bitmap))) {
                            break@prewarmLoop
                        }
                        cache.put(cacheKey, bitmap)
                    }
                } catch (_: Exception) {
                    // Skip broken icon
                }
                yield()
            }
        }
    }

    /**
     * Folder-category icon from the active pack. The built-in outline pack renders the outline
     * glyph that matches the category, any other pack is asked for a drawable named after it.
     * Returns null when the pack has nothing for the category, so the caller keeps our vector.
     */
    suspend fun loadCategoryIcon(
        category: AppCategory,
        sizePx: Int,
        densityDpi: Int,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "category|${category.name}|${activeIconPackPackage()}|$sizePx"
        cache[cacheKey]?.let { return@withContext it }
        val startGen = packGeneration
        val rendered = runCatching {
            if (builtInOutlineEnabled) {
                CategoryIconPack.outlineGlyph(category)?.let {
                    renderOutlineGlyphBitmap(it, sizePx).asImageBitmap()
                }
            } else {
                val pack = activeIconPack ?: return@runCatching null
                CategoryIconPack.candidateNames(category, pack.packageName).firstNotNullOfOrNull { name ->
                    pack.resolveNamedDrawable(name, densityDpi)
                        ?.toBitmap(width = sizePx, height = sizePx)
                        ?.asImageBitmap()
                }
            }
        }.getOrNull()
        if (rendered != null && packGeneration == startGen) cache.put(cacheKey, rendered)
        rendered
    }

    /**
     * Outline glyph for a folder whose name is not a category ("News", "Work", ...), drawn only
     * when the active pack is monochrome (built-in outline or an achromatic third-party pack).
     * Returns null when the pack is coloured or no keyword matches, so the caller keeps its own
     * fallback (first app icon, or the neutral folder glyph).
     */
    suspend fun loadFolderOutlineGlyph(
        folderName: String,
        sizePx: Int,
        densityDpi: Int,
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val glyph = CategoryIconPack.outlineGlyphForFolderName(folderName) ?: return@withContext null
        if (!builtInOutlineEnabled && !isActivePackMonochrome(densityDpi)) return@withContext null
        val cacheKey = "foldername|${glyph.name}|${activeIconPackPackage()}|$sizePx"
        cache[cacheKey]?.let { return@withContext it }
        val startGen = packGeneration
        val rendered = runCatching {
            renderOutlineGlyphBitmap(glyph, sizePx).asImageBitmap()
        }.getOrNull()
        if (rendered != null && packGeneration == startGen) cache.put(cacheKey, rendered)
        rendered
    }

    /**
     * True when the active pack draws achromatic glyphs (outline / monochrome packs). Sampled
     * from the first few drawables the pack maps, then remembered until the pack changes, so a
     * folder icon can drop our accent plate when the pack itself has no coloured tiles.
     */
    suspend fun isActivePackMonochrome(densityDpi: Int): Boolean = withContext(Dispatchers.IO) {
        // The built-in outline pack only draws white strokes: it is monochrome by construction.
        if (builtInOutlineEnabled) return@withContext true
        val key = activeIconPackPackage() ?: return@withContext false
        val cachedMono = monochromePacks[key]
        if (cachedMono != null) return@withContext cachedMono
        val pack = activeIconPack ?: return@withContext false
        val pixels = ArrayList<Int>()
        var sampled = 0
        for (name in pack.drawableNames().distinct().take(MONOCHROME_SAMPLE_SIZE)) {
            val drawable = pack.resolveNamedDrawable(name, densityDpi) ?: continue
            val bitmap = runCatching {
                drawable.toBitmap(width = MONOCHROME_SAMPLE_PX, height = MONOCHROME_SAMPLE_PX)
            }.getOrNull() ?: continue
            val buffer = IntArray(MONOCHROME_SAMPLE_PX * MONOCHROME_SAMPLE_PX)
            bitmap.getPixels(buffer, 0, MONOCHROME_SAMPLE_PX, 0, 0, MONOCHROME_SAMPLE_PX, MONOCHROME_SAMPLE_PX)
            buffer.forEach { pixels.add(it) }
            sampled++
        }
        if (sampled == 0) return@withContext false
        val result = CategoryIconPack.isAchromatic(pixels.toIntArray())
        monochromePacks[key] = result
        result
    }

    private const val MONOCHROME_SAMPLE_SIZE = 4
    private const val MONOCHROME_SAMPLE_PX = 24
    private val monochromePacks = ConcurrentHashMap<String, Boolean>()

    internal fun putForTest(
        packageName: String,
        userSerialNumber: Long,
        sizePx: Int,
        bitmap: ImageBitmap,
    ) {
        cache.put(key(packageName, userSerialNumber, sizePx), bitmap)
    }

    fun evict(packageName: String, userSerialNumber: Long? = null) {
        val prefix = if (userSerialNumber != null) {
            "$packageName|$userSerialNumber|"
        } else {
            "$packageName|"
        }
        cache.snapshot().keys
            .filter { it.startsWith(prefix) }
            .forEach { cache.remove(it) }
    }

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        val limitKb = cacheLimitKbAfterTrim(level)
        if (limitKb >= MAX_SIZE_KB) return
        if (limitKb <= 0) cache.evictAll() else cache.trimToSize(limitKb)
    }

    /**
     * Set when the system told us Home is visible again (TRIM_MEMORY_UI_VISIBLE): the cache was
     * trimmed while we were away, so the icons have to be warmed up again in the background.
     */
    private val prewarmRequested = java.util.concurrent.atomic.AtomicBoolean(false)

    fun requestPrewarm() {
        prewarmRequested.set(true)
    }

    /** True once after [requestPrewarm]; the caller then runs [prewarmAll] off the main thread. */
    fun consumePrewarmRequest(): Boolean = prewarmRequested.getAndSet(false)

    fun clear() {
        cache.evictAll()
    }

    fun sizeKb(): Int = cache.size()
}
