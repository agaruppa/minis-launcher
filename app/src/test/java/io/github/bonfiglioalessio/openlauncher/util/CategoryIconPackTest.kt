package io.github.bonfiglioalessio.openlauncher.util

import io.github.bonfiglioalessio.openlauncher.data.category.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryIconPackTest {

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
    fun `outline glyph resolves for the categories the outline pack knows`() {
        val resolved = AppCategory.entries.count { CategoryIconPack.outlineGlyph(it) != null }
        assertTrue("resolved=$resolved of ${AppCategory.entries.size}", resolved >= AppCategory.entries.size - 3)
        assertNotNull(CategoryIconPack.outlineGlyph(AppCategory.MESSENGERS))
        assertNotNull(CategoryIconPack.outlineGlyph(AppCategory.PHOTO))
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
