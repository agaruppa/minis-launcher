package io.github.bonfiglioalessio.openlauncher.data.category

import io.github.bonfiglioalessio.openlauncher.util.FolderIconStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderCategoryTest {

    @Test
    fun `every category display name maps back to its category`() {
        AppCategory.entries.forEach { category ->
            assertEquals(category, categoryForFolderName(category.displayName))
        }
    }

    @Test
    fun `legacy russian folder names still map to their category`() {
        assertEquals(AppCategory.INTERNET, categoryForFolderName("Интернет"))
        assertEquals(AppCategory.MESSENGERS, categoryForFolderName("Мессенджеры"))
        assertEquals(AppCategory.SOCIAL, categoryForFolderName("Соцсети"))
        assertEquals(AppCategory.MAIL, categoryForFolderName("Почта"))
        assertEquals(AppCategory.BANKS, categoryForFolderName("Банки"))
        assertEquals(AppCategory.PHOTO, categoryForFolderName("Фото"))
        assertEquals(AppCategory.MUSIC, categoryForFolderName("Музыка"))
        assertEquals(AppCategory.VIDEO, categoryForFolderName("Видео"))
        assertEquals(AppCategory.MAPS, categoryForFolderName("Карты"))
        assertEquals(AppCategory.SHOPPING, categoryForFolderName("Покупки"))
        assertEquals(AppCategory.FILES, categoryForFolderName("Файлы"))
        assertEquals(AppCategory.GAMES, categoryForFolderName("Игры"))
        assertEquals(AppCategory.UTILITIES, categoryForFolderName("Утилиты"))
        assertEquals(AppCategory.OTHER, categoryForFolderName("Разное"))
    }

    @Test
    fun `matching ignores case and surrounding spaces`() {
        assertEquals(AppCategory.MESSENGERS, categoryForFolderName("  messengers "))
        assertEquals(AppCategory.MAPS, categoryForFolderName("MAPS"))
        assertEquals(AppCategory.BANKS, categoryForFolderName("\tFinance\n"))
    }

    @Test
    fun `a hand-made folder has no category so the icon falls back`() {
        assertNull(categoryForFolderName("Work"))
        assertNull(categoryForFolderName("Messenger"))
        assertNull(categoryForFolderName("Games 2"))
        assertNull(categoryForFolderName(""))
        assertNull(categoryForFolderName("   "))
    }

    @Test
    fun `folder icon style defaults to the 2x2 grid`() {
        assertEquals(FolderIconStyle.GRID, FolderIconStyle.fromId(null))
        assertEquals(FolderIconStyle.GRID, FolderIconStyle.fromId(""))
        assertEquals(FolderIconStyle.GRID, FolderIconStyle.fromId("nope"))
        assertEquals(FolderIconStyle.GRID, FolderIconStyle.fromId("grid"))
        assertEquals(FolderIconStyle.CATEGORY, FolderIconStyle.fromId("category"))
        assertEquals("grid", FolderIconStyle.GRID.id)
        assertEquals("category", FolderIconStyle.CATEGORY.id)
    }
}
