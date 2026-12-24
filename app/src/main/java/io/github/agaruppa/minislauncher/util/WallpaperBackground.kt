package io.github.agaruppa.minislauncher.util

/**
 * What fills the Home screen behind the clock, widgets and rows, stored under the
 * `wallpaper_background` preference: the system wallpaper as before, a solid colour, or a
 * picture the owner picked ([IMAGE], kept in the launcher's private storage).
 */
enum class WallpaperBackground(val id: String) {
    SYSTEM("system"),
    COLOR("color"),
    IMAGE("image");

    companion object {
        val DEFAULT = SYSTEM

        fun fromId(id: String?): WallpaperBackground =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
