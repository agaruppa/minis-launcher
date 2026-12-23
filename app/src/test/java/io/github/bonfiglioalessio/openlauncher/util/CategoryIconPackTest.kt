package io.github.bonfiglioalessio.openlauncher.util

import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import io.github.bonfiglioalessio.openlauncher.data.category.AppCategory
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class CategoryIconPackTest {

    @After
    fun tearDown() {
        AppIconCache.setActiveIconPack(null)
        AppIconCache.clear()
    }

    @Test
    fun `every category offers pack slugs and asks for namespaced ids first`() {
        val names = CategoryIconPack.candidateNames(AppCategory.MESSENGERS, "com.example.outline")
        assertTrue(names.first() == "com.example.outline.messengers")
        assertTrue(names.contains("messengers"))
        assertTrue(names.size % 2 == 0)
        AppCategory.entries.forEach { category ->
            assertTrue("no slugs for $category", CategoryIconPack.slugs(category).isNotEmpty())
        }
    }

    @Test
    fun `every category resolves a non-empty outline glyph in the built-in pack`() {
        AppCategory.entries.forEach { category ->
            assertNotNull("no outline glyph for $category", CategoryIconPack.outlineGlyph(category))
        }
        assertNotNull(CategoryIconPack.outlineGlyph(AppCategory.MESSENGERS))
        assertNotNull(CategoryIconPack.outlineGlyph(AppCategory.PHOTO))
    }

    @Test
    fun `shopping resolves to the shopping glyph by category and by keyword`() {
        assertEquals(OutlineGlyph.SHOPPING, CategoryIconPack.outlineGlyph(AppCategory.SHOPPING))
        assertEquals(OutlineGlyph.SHOPPING, resolveOutlineGlyph("", "Shopping"))
        assertEquals(OutlineGlyph.SHOPPING, resolveOutlineGlyph("", "Shopping list"))
        listOf("shop", "store", "cart", "bag").forEach { keyword ->
            assertEquals(
                "keyword $keyword did not resolve to SHOPPING",
                OutlineGlyph.SHOPPING,
                resolveOutlineGlyph("com.example.$keyword", "Example $keyword"),
            )
        }
        assertTrue(CategoryIconPack.slugs(AppCategory.SHOPPING).contains("cart"))
    }

    @Test
    fun `news and other non-category folder names resolve to an outline glyph`() {
        assertEquals(OutlineGlyph.NEWSPAPER, CategoryIconPack.outlineGlyphForFolderName("News"))
        assertEquals(OutlineGlyph.NEWSPAPER, CategoryIconPack.outlineGlyphForFolderName("Новости"))
        assertEquals(OutlineGlyph.PHONE, CategoryIconPack.outlineGlyphForFolderName("Phone"))
        assertEquals(OutlineGlyph.MAIL, CategoryIconPack.outlineGlyphForFolderName("Gmail"))
        // A hand-made folder with no keyword keeps the neutral folder glyph (null here).
        assertNull(CategoryIconPack.outlineGlyphForFolderName("Работа"))
        assertNull(CategoryIconPack.outlineGlyphForFolderName("Мои"))
    }

    @Test
    fun `built-in outline pack is monochrome and draws every category glyph without a plate`() {
        AppIconCache.setBuiltInOutlineMode()
        runBlocking {
            assertTrue(AppIconCache.isActivePackMonochrome(420))
            val size = 96
            AppCategory.entries.forEach { category ->
                val bitmap = AppIconCache.loadCategoryIcon(category, size, 420)
                assertNotNull("no pack icon for $category", bitmap)
                val android = bitmap!!.asAndroidBitmap()
                assertEquals(size, android.width)
                val pixels = IntArray(size * size)
                android.getPixels(pixels, 0, size, 0, 0, size, size)
                val opaque = pixels.count { Color.alpha(it) > 32 }
                val chromatic = pixels.count { p ->
                    Color.alpha(p) > 32 &&
                        !(Color.red(p) == Color.green(p) && Color.green(p) == Color.blue(p))
                }
                assertTrue("$category drew no visible glyph", opaque > 20)
                assertEquals("$category drew coloured pixels (accent plate?)", 0, chromatic)
            }
        }
    }

    @Test
    fun `a folder with an arbitrary name gets an outline glyph or the neutral folder glyph, no plate`() {
        AppIconCache.setBuiltInOutlineMode()
        runBlocking {
            assertTrue(AppIconCache.isActivePackMonochrome(420))
            // Keyword match -> outline glyph.
            val news = AppIconCache.loadFolderOutlineGlyph("News", 96, 420)
            assertNotNull("News folder got no outline glyph", news)
            assertNotNull(AppIconCache.loadFolderOutlineGlyph("Shopping", 96, 420))
            // No keyword -> null, so the caller draws the white neutral folder vector.
            assertNull(AppIconCache.loadFolderOutlineGlyph("Работа", 96, 420))
            assertNull(AppIconCache.loadFolderOutlineGlyph("Мои", 96, 420))
            // The rendered folder glyph is achromatic too.
            val pixels = IntArray(96 * 96)
            news!!.asAndroidBitmap().getPixels(pixels, 0, 96, 0, 0, 96, 96)
            assertTrue(pixels.count { Color.alpha(it) > 32 } > 20)
            assertEquals(
                0,
                pixels.count { p ->
                    Color.alpha(p) > 32 &&
                        !(Color.red(p) == Color.green(p) && Color.green(p) == Color.blue(p))
                },
            )
        }
    }

    @Test
    fun `with no pack active the category falls back to the bundled accent vector`() {
        AppIconCache.setActiveIconPack(null)
        runBlocking {
            assertFalse(AppIconCache.isActivePackMonochrome(420))
            assertNull(AppIconCache.loadCategoryIcon(AppCategory.SHOPPING, 96, 420))
            assertNull(AppIconCache.loadFolderOutlineGlyph("News", 96, 420))
        }
    }

    @Test
    fun `white glyphs on transparency count as an achromatic pack`() {
        val white = 0xFFFFFFFF.toInt()
        val grey = 0xFF808080.toInt()
        val transparent = 0x00000000
        val pixels = IntArray(64) { index ->
            when (index % 3) {
                0 -> white
                1 -> grey
                else -> transparent
            }
        }
        assertTrue(CategoryIconPack.isAchromatic(pixels))
    }

    @Test
    fun `coloured glyphs are not an achromatic pack`() {
        val green = 0xFF34D399.toInt()
        val blue = 0xFF60A5FA.toInt()
        val pixels = IntArray(32) { index -> if (index % 2 == 0) green else blue }
        assertFalse(CategoryIconPack.isAchromatic(pixels))
    }

    @Test
    fun `an empty sample is not treated as monochrome`() {
        assertFalse(CategoryIconPack.isAchromatic(IntArray(0)))
        assertFalse(CategoryIconPack.isAchromatic(IntArray(16) { 0x00000000 }))
    }

    @Test
    fun `candidate names are distinct per pack`() {
        val names = CategoryIconPack.candidateNames(AppCategory.PHOTO, "com.example.outline")
        assertEquals(names.size, names.distinct().size)
        assertTrue(names.contains("gallery"))
    }
}
