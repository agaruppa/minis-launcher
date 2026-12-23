package io.github.agaruppa.minislauncher.util

import org.robolectric.RuntimeEnvironment
import io.github.agaruppa.minislauncher.ui.components.folderIconReady
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import android.content.Context

/**
 * Home must never draw a first frame with the system's coloured icons while the owner has an icon
 * pack: that frame was the flash reported from 1.0.9 / 1.0.10.
 */
@RunWith(RobolectricTestRunner::class)
class IconPackStartupTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        context.getSharedPreferences("minis_icon_pack_startup", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `an absent value means nothing was ever stored`() {
        assertEquals(IconPackStartup.Unknown, parseIconPackStartup(null))
        assertEquals(IconPackStartup.Unknown, IconPackStartupStore.read(context))
    }

    @Test
    fun `an empty value is the owner having no pack`() {
        assertEquals(IconPackStartup.NoPack, parseIconPackStartup(""))
        assertEquals(IconPackStartup.NoPack, parseIconPackStartup("   "))
        assertEquals("", iconPackStartupValue(null))
        assertEquals("", iconPackStartupValue("  "))
    }

    @Test
    fun `a stored package round-trips through the store`() {
        IconPackStartupStore.write(context, "com.arjunarora.pix_you_cornflower_dark_icons")
        assertEquals(
            IconPackStartup.Pack("com.arjunarora.pix_you_cornflower_dark_icons"),
            IconPackStartupStore.read(context),
        )

        IconPackStartupStore.write(context, null)
        assertEquals(IconPackStartup.NoPack, IconPackStartupStore.read(context))
    }

    @Test
    fun `the first frame uses the last known pack, not the default`() {
        val startup = IconPackStartup.Pack(BUILTIN_OUTLINE_ICON_PACK)
        assertEquals(BUILTIN_OUTLINE_ICON_PACK, homeStartupIconPack(inMemory = null, startup = startup))
        assertEquals(BUILTIN_OUTLINE_ICON_PACK, homeStartupIconPack(BUILTIN_OUTLINE_ICON_PACK, startup))
    }

    @Test
    fun `with no stored pack the first frame is the default one`() {
        assertNull(homeStartupIconPack(null, IconPackStartup.Unknown))
        assertNull(homeStartupIconPack(null, IconPackStartup.NoPack))
    }

    @Test
    fun `home waits while the stored pack is not in memory yet`() {
        val startup = IconPackStartup.Pack("com.example.pack")
        // Prefs have not arrived: the cached pack is the owner's, so drawing anything now would
        // be the coloured default frame.
        assertFalse(homeIconsReady(prefsReady = false, prefsPack = null, packInMemory = null, startup = startup))
        // Prefs arrived and ask for a pack the memory does not hold yet.
        assertFalse(
            homeIconsReady(prefsReady = true, prefsPack = "com.example.pack", packInMemory = null, startup = startup),
        )
        // The user switched packs: the old one must not be drawn either.
        assertFalse(
            homeIconsReady(
                prefsReady = true,
                prefsPack = "com.example.pack",
                packInMemory = "com.example.other",
                startup = startup,
            ),
        )
    }

    @Test
    fun `home draws at once when the pack in memory is the one the prefs ask for`() {
        assertTrue(
            homeIconsReady(
                prefsReady = true,
                prefsPack = "com.example.pack",
                packInMemory = "com.example.pack",
                startup = IconPackStartup.Pack("com.example.pack"),
            ),
        )
    }

    @Test
    fun `home draws the system icons only when the owner really has no pack`() {
        assertTrue(
            homeIconsReady(prefsReady = true, prefsPack = null, packInMemory = null, startup = IconPackStartup.NoPack),
        )
        assertTrue(
            homeIconsReady(prefsReady = false, prefsPack = null, packInMemory = null, startup = IconPackStartup.NoPack),
        )
        assertTrue(
            homeIconsReady(prefsReady = false, prefsPack = null, packInMemory = null, startup = IconPackStartup.Unknown),
        )
    }

    @Test
    fun `a folder icon with a pack is not drawn until its glyph is there`() {
        // No pack: the coloured fallbacks are the right answer from the first frame.
        assertTrue(folderIconReady(packKey = null, cachedGlyph = null, knownMonochrome = null))
        // Pack chosen, nothing resolved: no coloured stand-in for a frame.
        assertFalse(folderIconReady(packKey = "com.example.pack", cachedGlyph = null, knownMonochrome = null))
        // Glyph already rendered, or the pack's monochrome verdict known: draw it.
        assertTrue(folderIconReady(packKey = "com.example.pack", cachedGlyph = null, knownMonochrome = false))
    }
}
