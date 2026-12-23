package io.github.bonfiglioalessio.openlauncher.util

import io.github.bonfiglioalessio.openlauncher.data.category.AppCategory

/**
 * Bridges Home folder categories to the active icon pack.
 *
 * An outline / monochrome pack ships generic ids such as `messengers`, `phone` or `gallery`, not
 * our `ic_category_*` vectors, so a category folder asks the pack for those ids first and only
 * falls back to the bundled vector when the pack has nothing suitable.
 */
object CategoryIconPack {

    /** Drawable ids an icon pack usually uses for a category, most specific first. */
    private val SLUGS: Map<AppCategory, List<String>> = mapOf(
        AppCategory.AI to listOf("ai", "chatgpt", "assistant"),
        AppCategory.INTERNET to listOf("browser", "internet", "web"),
        AppCategory.MESSENGERS to listOf("messengers", "messenger", "chat", "sms"),
        AppCategory.SOCIAL to listOf("social", "instagram", "facebook"),
        AppCategory.MAIL to listOf("mail", "email", "gmail"),
        AppCategory.BANKS to listOf("finance", "bank", "banks", "wallet"),
        AppCategory.PHOTO to listOf("photo", "photos", "gallery", "camera"),
        AppCategory.MUSIC to listOf("music", "audio"),
        AppCategory.VIDEO to listOf("video", "videos", "youtube", "cinema"),
        AppCategory.MAPS to listOf("maps", "map", "navigation"),
        AppCategory.SHOPPING to listOf("shopping", "shop", "store", "cart", "bag", "basket"),
        AppCategory.FILES to listOf("files", "folder", "file"),
        AppCategory.GAMES to listOf("games", "game"),
        AppCategory.UTILITIES to listOf("tools", "utilities", "settings"),
        AppCategory.OTHER to listOf("apps", "folder"),
    )

    /**
     * Representative package names the built-in outline pack already knows: the category glyph is
     * resolved through the same keyword table as an app icon, so it is drawn by the same renderer.
     */
    private val OUTLINE_PROXIES: Map<AppCategory, String> = mapOf(
        AppCategory.AI to "com.openai.chatgpt",
        AppCategory.INTERNET to "browser",
        AppCategory.MESSENGERS to "whatsapp",
        AppCategory.SOCIAL to "instagram",
        AppCategory.MAIL to "mail",
        AppCategory.BANKS to "bank",
        AppCategory.PHOTO to "photo",
        AppCategory.MUSIC to "music",
        AppCategory.VIDEO to "com.netflix.mediaclient",
        AppCategory.MAPS to "maps",
        AppCategory.SHOPPING to "shopping",
        AppCategory.FILES to "com.google.android.documentsui",
        AppCategory.GAMES to "com.discord",
        AppCategory.UTILITIES to "com.android.settings",
        AppCategory.OTHER to "com.android.settings",
    )

    /**
     * Last-resort glyph per category, used when the keyword table has no match for the proxy
     * package. Guarantees every category folder has an outline glyph in the built-in pack.
     */
    private val OUTLINE_FALLBACK_GLYPHS: Map<AppCategory, OutlineGlyph> = mapOf(
        AppCategory.AI to OutlineGlyph.AI_SPARKLE,
        AppCategory.INTERNET to OutlineGlyph.BROWSER_GLOBE,
        AppCategory.MESSENGERS to OutlineGlyph.MESSAGES,
        AppCategory.SOCIAL to OutlineGlyph.INSTAGRAM,
        AppCategory.MAIL to OutlineGlyph.MAIL,
        AppCategory.BANKS to OutlineGlyph.WALLET_BANK,
        AppCategory.PHOTO to OutlineGlyph.PHOTOS,
        AppCategory.MUSIC to OutlineGlyph.MUSIC_NOTE,
        AppCategory.VIDEO to OutlineGlyph.VIDEO_STREAM,
        AppCategory.MAPS to OutlineGlyph.MAPS_PIN,
        AppCategory.SHOPPING to OutlineGlyph.SHOPPING,
        AppCategory.FILES to OutlineGlyph.FOLDER_FILES,
        AppCategory.GAMES to OutlineGlyph.GAME_DISCORD,
        AppCategory.UTILITIES to OutlineGlyph.SETTINGS,
        AppCategory.OTHER to OutlineGlyph.FOLDER_FILES,
    )

    fun slugs(category: AppCategory): List<String> = SLUGS[category].orEmpty()

    /** Drawable names to ask the pack for: its own namespaced ids first, then the plain names. */
    fun candidateNames(category: AppCategory, packPackage: String): List<String> =
        slugs(category)
            .flatMap { listOf("$packPackage.$it", it) }
            .distinct()

    /** Outline glyph for a category in the built-in outline pack, or null when none matches. */
    fun outlineGlyph(category: AppCategory): OutlineGlyph? =
        OUTLINE_PROXIES[category]?.let { resolveOutlineGlyph(it) }
            ?: OUTLINE_FALLBACK_GLYPHS[category]

    /**
     * Outline glyph for a folder the organiser did not name after a category (a hand-made folder
     * such as "News" or "Work"): matched on the folder name through the same keyword table.
     * Returns null when nothing matches, so the caller draws the neutral folder glyph.
     */
    fun outlineGlyphForFolderName(folderName: String): OutlineGlyph? =
        resolveOutlineGlyph("", folderName)

    /**
     * True when a pack's pixels carry no colour: outline and monochrome packs draw white or grey
     * strokes, so our accent plate would look wrong behind them.
     */
    fun isAchromatic(
        pixels: IntArray,
        opaqueThreshold: Int = 32,
        saturationThreshold: Float = 0.18f,
        achromaticShare: Float = 0.85f,
    ): Boolean {
        var opaque = 0
        var chromatic = 0
        for (pixel in pixels) {
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < opaqueThreshold) continue
            opaque++
            val r = ((pixel shr 16) and 0xFF) / 255f
            val g = ((pixel shr 8) and 0xFF) / 255f
            val b = (pixel and 0xFF) / 255f
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            val saturation = if (max <= 0f) 0f else (max - min) / max
            if (saturation > saturationThreshold) chromatic++
        }
        if (opaque == 0) return false
        return 1f - chromatic.toFloat() / opaque >= achromaticShare
    }
}
