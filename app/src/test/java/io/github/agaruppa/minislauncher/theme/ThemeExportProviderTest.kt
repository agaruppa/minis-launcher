package io.github.agaruppa.minislauncher.theme

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/**
 * The provider answers `query` on `/v1/theme` with one row of eleven columns and refuses every
 * write, so the weather app can only ever read the colours.
 */
@RunWith(RobolectricTestRunner::class)
class ThemeExportProviderTest {

    private fun provider(): ThemeExportProvider =
        Robolectric.setupContentProvider(ThemeExportProvider::class.java, ThemeExportProvider.AUTHORITY)

    @Test
    fun `query returns the eleven column row`() {
        val provider = provider()
        val cursor = provider.query(ThemeExportProvider.URI, null, null, null, null)
        assertNotNull(cursor)
        cursor!!
        assertEquals(ThemeSnapshot.COLUMNS, cursor.columnNames.toList())
        assertEquals(11, cursor.columnCount)
        assertTrue(cursor.moveToFirst())
        assertEquals(1, cursor.count)
        assertEquals("vnd.android.cursor.item/v1.theme", provider.getType(ThemeExportProvider.URI))
        provider.shutdown()
    }

    @Test
    fun `another path is not answered`() {
        val provider = provider()
        val other = Uri.parse("content://${ThemeExportProvider.AUTHORITY}/v1/other")
        assertNull(provider.query(other, null, null, null, null))
        assertNull(provider.getType(other))
        provider.shutdown()
    }

    @Test
    fun `the theme is read only`() {
        val provider = provider()
        assertThrows(UnsupportedOperationException::class.java) {
            provider.insert(ThemeExportProvider.URI, null)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            provider.update(ThemeExportProvider.URI, null, null, null)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            provider.delete(ThemeExportProvider.URI, null, null)
        }
        provider.shutdown()
    }
}
