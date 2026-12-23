package io.github.bonfiglioalessio.openlauncher.util

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppIconCacheTest {

    @Before
    fun setUp() {
        AppIconCache.clear()
    }

    private fun testBitmap(width: Int = 96, height: Int = 96) =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).asImageBitmap()

    @Test
    fun `cache keys isolate identical packageName across userSerialNumbers`() {
        val personalBmp = testBitmap()
        val workBmp = testBitmap()

        AppIconCache.putForTest("com.chat.app", 0L, 96, personalBmp)
        AppIconCache.putForTest("com.chat.app", 10L, 96, workBmp)

        assertNotNull(AppIconCache.getIfCached("com.chat.app", 0L, 96))
        assertNotNull(AppIconCache.getIfCached("com.chat.app", 10L, 96))

        AppIconCache.evict("com.chat.app", 0L)

        assertNull(AppIconCache.getIfCached("com.chat.app", 0L, 96))
        assertNotNull(AppIconCache.getIfCached("com.chat.app", 10L, 96))
    }

    @Test
    fun `trimMemory keeps half of the cache on RUNNING_LOW instead of wiping it`() {
        // 32 x 256 KB = 8192 KB, i.e. the whole 8 MB cap is full.
        repeat(32) { idx ->
            AppIconCache.putForTest("com.app.$idx", 0L, 256, testBitmap(256, 256))
        }
        val before = AppIconCache.sizeKb()
        assertTrue("sizeKb=$before", before > AppIconCache.MAX_SIZE_KB / 2)

        AppIconCache.trimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)

        val after = AppIconCache.sizeKb()
        assertTrue("cache was wiped: sizeKb=$after", after > 0)
        assertTrue("sizeKb=$after over the RUNNING_LOW limit", after <= AppIconCache.MAX_SIZE_KB / 2)
        // The most recently used entries survive the trim.
        assertNotNull(AppIconCache.getIfCached("com.app.31", 0L, 256))
        assertNull(AppIconCache.getIfCached("com.app.0", 0L, 256))
    }

    @Test
    fun `trimMemory trims to 55 percent on UI_HIDDEN and clears on MODERATE`() {
        repeat(32) { idx ->
            AppIconCache.putForTest("com.hidden.$idx", 0L, 256, testBitmap(256, 256))
        }
        AppIconCache.trimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        val afterHidden = AppIconCache.sizeKb()
        assertTrue("sizeKb=$afterHidden", afterHidden > 0)
        assertTrue(
            "sizeKb=$afterHidden over 55% of ${AppIconCache.MAX_SIZE_KB}",
            afterHidden <= (AppIconCache.MAX_SIZE_KB * 55) / 100,
        )

        AppIconCache.trimMemory(ComponentCallbacks2.TRIM_MEMORY_MODERATE)
        assertEquals(0, AppIconCache.sizeKb())
    }

    @Test
    fun `cacheLimitKbAfterTrim maps every trim level to a share of the cache`() {
        val max = 8192
        assertEquals(max, cacheLimitKbAfterTrim(0, max))
        assertEquals(max, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE - 1, max))
        assertEquals(max / 2, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE, max))
        assertEquals(max / 4, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL, max))
        assertEquals(max / 2, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW, max))
        assertEquals((max * 55) / 100, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN, max))
        assertEquals((max * 40) / 100, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND, max))
        assertEquals(0, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_MODERATE, max))
        assertEquals(0, cacheLimitKbAfterTrim(ComponentCallbacks2.TRIM_MEMORY_COMPLETE, max))
    }

    @Test
    fun `prewarm request is consumed once`() {
        // Drain any request left over by another test.
        AppIconCache.consumePrewarmRequest()
        assertFalse(AppIconCache.consumePrewarmRequest())

        AppIconCache.requestPrewarm()
        assertTrue(AppIconCache.consumePrewarmRequest())
        assertFalse(AppIconCache.consumePrewarmRequest())
    }

    @Test
    fun `cache respects its upper bound`() {
        val max = AppIconCache.MAX_SIZE_KB
        // 1024x1024 ARGB_8888 is 4096 KB per icon; putting 3 must evict the oldest and stay <= max.
        repeat(3) { idx ->
            AppIconCache.putForTest("com.big.$idx", 0L, 1024, testBitmap(1024, 1024))
        }
        assertTrue("sizeKb=${AppIconCache.sizeKb()} exceeded $max", AppIconCache.sizeKb() <= max)
        assertNotNull(AppIconCache.getIfCached("com.big.2", 0L, 1024))
        assertNull(AppIconCache.getIfCached("com.big.0", 0L, 1024))
    }

    @Test
    fun `iconBitmapSizeKb reflects allocationByteCount across bitmap configs`() {
        val argb = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
        val rgb565 = Bitmap.createBitmap(128, 128, Bitmap.Config.RGB_565).asImageBitmap()

        assertEquals(64, iconBitmapSizeKb(argb))
        assertEquals(32, iconBitmapSizeKb(rgb565))
    }

    @Test
    fun `shouldContinuePrewarm stops before exceeding budget and preserves warm favorites`() {
        val budget = AppIconCache.PREWARM_BUDGET_KB
        assertTrue(shouldContinuePrewarm(currentSizeKb = budget - 457, incomingSizeKb = 457))
        assertFalse(shouldContinuePrewarm(currentSizeKb = budget - 457, incomingSizeKb = 458))
        assertFalse(shouldContinuePrewarm(currentSizeKb = budget))

        // Warm a favorite first, then simulate prewarm loop inserting 512 KB entries up to budget
        AppIconCache.putForTest("com.fav.app", 0L, 256, testBitmap(256, 256)) // 256 KB
        var idx = 0
        while (shouldContinuePrewarm(AppIconCache.sizeKb(), 512)) {
            AppIconCache.putForTest("com.drawer.$idx", 0L, 362, testBitmap(362, 362)) // ~512 KB
            idx++
        }
        assertNotNull(AppIconCache.getIfCached("com.fav.app", 0L, 256))
        assertTrue(AppIconCache.sizeKb() <= AppIconCache.PREWARM_BUDGET_KB)
    }
}
