package io.github.agaruppa.minislauncher.data.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.Outline
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Looper
import android.os.Process
import android.util.SizeF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import io.github.agaruppa.minislauncher.data.model.DEFAULT_WIDGET_CORNER_RADIUS_DP
import io.github.agaruppa.minislauncher.data.model.MAX_HOME_WIDGETS
import io.github.agaruppa.minislauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.agaruppa.minislauncher.data.model.clampWidgetCornerRadiusDp
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
class HomeWidgetHostLogicTest {

    @Test
    fun `needsInitialConfiguration respects optional configuration flag on API 28+`() {
        assertFalse(needsInitialConfiguration(hasConfigureComponent = false, widgetFeatures = 0, sdkInt = 34))
        assertTrue(needsInitialConfiguration(hasConfigureComponent = true, widgetFeatures = 0, sdkInt = 34))
        assertFalse(
            needsInitialConfiguration(
                hasConfigureComponent = true,
                widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL,
                sdkInt = Build.VERSION_CODES.P,
            )
        )
        // Below API 28, widgetFeatures does not exist, so any configure component triggers config.
        assertTrue(
            needsInitialConfiguration(
                hasConfigureComponent = true,
                widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL,
                sdkInt = Build.VERSION_CODES.O_MR1,
            )
        )
    }

    @Test
    fun `isWidgetReconfigurable checks WIDGET_FEATURE_RECONFIGURABLE on API 28+`() {
        assertFalse(isWidgetReconfigurable(hasConfigureComponent = false, widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE, sdkInt = 34))
        assertFalse(isWidgetReconfigurable(hasConfigureComponent = true, widgetFeatures = 0, sdkInt = 34))
        assertTrue(
            isWidgetReconfigurable(
                hasConfigureComponent = true,
                widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE,
                sdkInt = Build.VERSION_CODES.P,
            )
        )
        assertTrue(
            isWidgetReconfigurable(
                hasConfigureComponent = true,
                widgetFeatures = 0,
                sdkInt = Build.VERSION_CODES.O_MR1,
            )
        )
    }

    @Test
    fun `estimateWidgetCellSpan maps dp sizes into 1 to 4 cells`() {
        assertEquals(1, estimateWidgetCellSpan(40))
        assertEquals(2, estimateWidgetCellSpan(110))
        assertEquals(3, estimateWidgetCellSpan(180))
        assertEquals(4, estimateWidgetCellSpan(250))
        assertEquals(4, estimateWidgetCellSpan(600))
    }

    @Test
    fun `shouldDisallowParentIntercept only steals vertical scroll inside scrollable widgets`() {
        assertFalse(shouldDisallowParentIntercept(dx = 2f, dy = 4f, touchSlop = 8f, hasScrollableChild = true))
        assertTrue(shouldDisallowParentIntercept(dx = 3f, dy = 18f, touchSlop = 8f, hasScrollableChild = true))
        assertFalse(shouldDisallowParentIntercept(dx = 24f, dy = 5f, touchSlop = 8f, hasScrollableChild = true))
        assertFalse(shouldDisallowParentIntercept(dx = 3f, dy = 18f, touchSlop = 8f, hasScrollableChild = false))
    }

    @Test
    fun `filterWidgetProviders excludes private profiles and filters by normalized app or widget label`() {
        val profile = Process.myUserHandle()
        val p1 = WidgetProviderItem(
            provider = ComponentName("com.weather", "com.weather.ForecastWidget"),
            profile = profile,
            userSerialNumber = 0L,
            isWorkProfile = false,
            appLabel = "Breezy Weather",
            widgetLabel = "4-Day Forecast",
            minWidthDp = 250,
            minHeightDp = 110,
            spanX = 4,
            spanY = 2,
            description = null,
            providerInfo = AppWidgetProviderInfo(),
        )
        val pWork = p1.copy(
            provider = ComponentName("com.calendar", "com.calendar.AgendaWidget"),
            userSerialNumber = 10L,
            isWorkProfile = true,
            appLabel = "Calendar",
            widgetLabel = "Agenda",
        )
        val pPrivate = p1.copy(
            provider = ComponentName("com.vault", "com.vault.SecretWidget"),
            userSerialNumber = 15L,
            isWorkProfile = false,
            appLabel = "Secret Vault",
            widgetLabel = "Notes",
        )

        val all = filterWidgetProviders(listOf(p1, pWork, pPrivate), "", setOf(15L))
        assertEquals(listOf(p1, pWork), all)

        val byApp = filterWidgetProviders(listOf(p1, pWork, pPrivate), "breezy", setOf(15L))
        assertEquals(listOf(p1), byApp)

        val byWidget = filterWidgetProviders(listOf(p1, pWork, pPrivate), "agenda", setOf(15L))
        assertEquals(listOf(pWork), byWidget)
    }

    @Test
    fun `detachFromParent allows safely moving a host view between parent containers`() {
        val context = RuntimeEnvironment.getApplication()
        val firstParent = FrameLayout(context)
        val secondParent = FrameLayout(context)
        val child = View(context)

        firstParent.addView(child)
        assertSame(firstParent, child.parent)

        detachFromParent(child)
        secondParent.addView(child)
        assertSame(secondParent, child.parent)
        assertEquals(0, firstParent.childCount)
    }

    @Test
    fun `persisting widget ids protect in-flight ids from orphan cleanup`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertFalse(manager.hasPersistingOps())
        assertTrue(manager.isProtectedFromOrphanCleanup(77) == false)

        manager.markPersisting(77)
        assertTrue(manager.hasPersistingOps())
        assertTrue(manager.isProtectedFromOrphanCleanup(77))

        manager.clearPersisting(77)
        assertFalse(manager.hasPersistingOps())
        assertFalse(manager.isProtectedFromOrphanCleanup(77))
    }

    @Test
    fun `releaseHostView detaches from AndroidViewHolder while preserving cached view`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val parent = FrameLayout(context)
        val view = manager.getOrCreateHostView(55, info)
        parent.addView(view)
        assertSame(parent, view.parent)

        manager.releaseHostView(view)
        assertEquals(null, view.parent)
        assertSame(view, manager.getOrCreateHostView(55, info))
    }

    @Test
    fun `shouldApplyHostViewSize only triggers update when dimensions change`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewSize(12, 320, 152))
        assertFalse(manager.shouldApplyHostViewSize(12, 320, 152))
        assertTrue(manager.shouldApplyHostViewSize(12, 320, 200))
        manager.clearAppliedSize(12)
        assertTrue(manager.shouldApplyHostViewSize(12, 320, 200))
    }

    @Test
    fun `canStartAddWidget enforces pendingOp exclusivity and MAX_HOME_WIDGETS cap`() {
        assertFalse(canStartAddWidget(hasPendingOp = true, currentWidgetCount = 0))
        assertFalse(canStartAddWidget(hasPendingOp = false, currentWidgetCount = MAX_HOME_WIDGETS))
        assertTrue(canStartAddWidget(hasPendingOp = false, currentWidgetCount = MAX_HOME_WIDGETS - 1))
    }

    @Test
    fun `getOrCreateHostView zeroes padding and releaseHostView clears longPress callback`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }

        val view = manager.getOrCreateHostView(91, info) as OpenLauncherAppWidgetHostView
        assertEquals(0, view.paddingLeft)
        assertEquals(0, view.paddingTop)
        assertEquals(0, view.paddingRight)
        assertEquals(0, view.paddingBottom)

        view.onLongPressWidget = {}
        manager.releaseHostView(view)
        assertNull(view.onLongPressWidget)
    }

    @Test
    fun `groupWidgetProvidersByApp groups by package and isolates Work Profile`() {
        val personal = Process.myUserHandle()
        val calMonth = WidgetProviderItem(
            provider = ComponentName("com.cal", "com.cal.Month"),
            profile = personal,
            userSerialNumber = 0L,
            isWorkProfile = false,
            appLabel = "Calendar",
            widgetLabel = "Month view",
            minWidthDp = 250,
            minHeightDp = 250,
            spanX = 4,
            spanY = 4,
            description = null,
            providerInfo = AppWidgetProviderInfo(),
        )
        val calSchedule = calMonth.copy(
            provider = ComponentName("com.cal", "com.cal.Schedule"),
            widgetLabel = "Schedule",
        )
        val calWork = calMonth.copy(
            userSerialNumber = 10L,
            isWorkProfile = true,
            widgetLabel = "Work schedule",
        )

        val groups = groupWidgetProvidersByApp(listOf(calMonth, calSchedule, calWork))
        assertEquals(2, groups.size)
        assertEquals(false, groups[0].isWorkProfile)
        assertEquals(listOf("Month view", "Schedule"), groups[0].widgets.map { it.widgetLabel })
        assertEquals(true, groups[1].isWorkProfile)
        assertEquals(listOf("Work schedule"), groups[1].widgets.map { it.widgetLabel })
    }

    @Test
    fun `buildOpenLauncherMonochromeColorMatrix keeps chroma of warm alerts with intact alpha`() {
        val values = buildOpenLauncherMonochromeColorMatrix().array
        assertEquals(20, values.size)
        // Alpha channel row [0, 0, 0, 1, 0] must remain untouched
        assertEquals(0f, values[15], 0.001f)
        assertEquals(0f, values[16], 0.001f)
        assertEquals(0f, values[17], 0.001f)
        assertEquals(1f, values[18], 0.001f)
        assertEquals(0f, values[19], 0.001f)
        // Negative shadow offset of the ink curve survives in every RGB row
        assertEquals(-18f, values[4], 0.001f)
        assertEquals(-18f, values[9], 0.001f)
        assertEquals(-18f, values[14], 0.001f)
        // Chroma gain is what separates the channels now: m[0] - m[5] == k, m[6] - m[11] == k,
        // m[12] - m[2] == k (the gain sits on the channel's own luminance weight).
        assertEquals(0.75f, MONOCHROME_CHROMA_GAIN, 0.0001f)
        assertEquals(0.75f, values[0] - values[5], 0.001f)
        assertEquals(0.75f, values[6] - values[11], 0.001f)
        assertEquals(0.75f, values[12] - values[2], 0.001f)
        // Coefficients from the plan: row_R [0.82881, 0.26455, 0.02664, 0, -18]
        assertEquals(0.82881f, values[0], 0.0001f)
        assertEquals(0.26455f, values[1], 0.0001f)
        assertEquals(0.02664f, values[2], 0.0001f)
        assertEquals(0.07881f, values[5], 0.0001f)
        assertEquals(1.01455f, values[6], 0.0001f)
        assertEquals(0.77664f, values[12], 0.0001f)
        // The default argument is the constant, nothing else
        assertArrayEquals(
            buildOpenLauncherMonochromeColorMatrix(MONOCHROME_CHROMA_GAIN).array,
            values,
            0f,
        )
    }

    @Test
    fun `monochrome color matrix keeps greys pixel identical to the zero-gain matrix`() {
        val gain = buildOpenLauncherMonochromeColorMatrix(MONOCHROME_CHROMA_GAIN).array
        val zero = buildOpenLauncherMonochromeColorMatrix(0f).array
        for (grey in intArrayOf(0x000000, 0x010101, 0x404040, 0x808080, 0xC0C0C0, 0xFFFFFF)) {
            val withGain = applyMatrixToRgb(gain, grey)
            val legacy = applyMatrixToRgb(zero, grey)
            for (channel in 0..2) {
                // Grey has no chroma, so the gain term k * (C - L) is exactly zero
                assertEquals(legacy[channel], withGain[channel], 0.001f)
                assertEquals(withGain[0], withGain[channel], 0.001f)
            }
        }
        // 128 grey goes through the ink curve unchanged by the gain: 1.12 * 128 - 18 = 125.36
        assertEquals(125.36f, applyMatrixToRgb(gain, 0x808080)[0], 0.01f)
    }

    @Test
    fun `monochrome color matrix keeps warm alert colours chromatic at the default gain`() {
        val gain = buildOpenLauncherMonochromeColorMatrix().array
        val zero = buildOpenLauncherMonochromeColorMatrix(0f).array
        // Values from the plan: #E53935, #FB8C00, #FDD835 at k = 0.75
        assertEquals(listOf(188, 59, 56), clampMatrixToRgb(gain, 0xFFE53935.toInt()).toList())
        assertEquals(listOf(227, 144, 39), clampMatrixToRgb(gain, 0xFFFB8C00.toInt()).toList())
        assertEquals(listOf(250, 222, 100), clampMatrixToRgb(gain, 0xFFFDD835.toInt()).toList())
        // ... and at k = 0 they are the old greys
        assertEquals(listOf(87, 87, 87), clampMatrixToRgb(zero, 0xFFE53935.toInt()).toList())
        assertEquals(listOf(154, 154, 154), clampMatrixToRgb(zero, 0xFFFB8C00.toInt()).toList())
        assertEquals(listOf(220, 220, 220), clampMatrixToRgb(zero, 0xFFFDD835.toInt()).toList())
        // Chroma is unmistakable: red stays far above blue
        for (colour in intArrayOf(0xFFE53935.toInt(), 0xFFFB8C00.toInt(), 0xFFFDD835.toInt())) {
            val rgb = clampMatrixToRgb(gain, colour)
            assertTrue("expected R - B >= 100 for ${Integer.toHexString(colour)}", rgb[0] - rgb[2] >= 100)
            assertTrue(clampMatrixToRgb(zero, colour)[0] - clampMatrixToRgb(zero, colour)[2] == 0)
        }
        // A near-neutral launcher text colour (#E6E1E5) drifts at most 3/255 from its grey ink
        val ink = applyMatrixToRgb(zero, 0xFFE6E1E5.toInt())[0]
        val text = clampMatrixToRgb(gain, 0xFFE6E1E5.toInt())
        for (channel in 0..2) {
            assertEquals(ink, text[channel].toFloat(), 3f)
        }
    }

    @Test
    fun `monochrome color matrix with zero gain is byte identical to the legacy matrix`() {
        val legacy = ColorMatrix().apply { setSaturation(0f) }.apply {
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.12f, 0f, 0f, 0f, -18f,
                        0f, 1.12f, 0f, 0f, -18f,
                        0f, 0f, 1.12f, 0f, -18f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }
        assertArrayEquals(legacy.array, buildOpenLauncherMonochromeColorMatrix(0f).array, 0f)
    }

    @Test
    fun `monochrome color matrix alpha row stays identity and channels clamp at 0 and 255`() {
        val gain = buildOpenLauncherMonochromeColorMatrix().array
        assertEquals(0f, gain[15], 0f)
        assertEquals(0f, gain[16], 0f)
        assertEquals(0f, gain[17], 0f)
        assertEquals(1f, gain[18], 0f)
        assertEquals(0f, gain[19], 0f)
        // White stays white, black stays black (both already clamped by the ink curve)
        assertEquals(listOf(255, 255, 255), clampMatrixToRgb(gain, 0xFFFFFFFF.toInt()).toList())
        assertEquals(listOf(0, 0, 0), clampMatrixToRgb(gain, 0xFF000000.toInt()).toList())
        // A saturated colour cannot overflow the byte range
        for (colour in intArrayOf(0xFFFF0000.toInt(), 0xFF00FF00.toInt(), 0xFF0000FF.toInt())) {
            val rgb = clampMatrixToRgb(gain, colour)
            for (channel in 0..2) {
                assertTrue(rgb[channel] in 0..255)
            }
        }
    }

    @Test
    fun `monochrome color matrix rows always sum to the tone slope for any gain`() {
        for (k in floatArrayOf(0f, 0.4f, 0.75f, 1f)) {
            val m = buildOpenLauncherMonochromeColorMatrix(k).array
            for (row in 0..2) {
                val base = row * 5
                assertEquals(1.12f, m[base] + m[base + 1] + m[base + 2], 1e-4f)
                assertEquals(-18f, m[base + 4], 0f)
                assertEquals(0f, m[base + 3], 0f)
            }
            // Alpha row is never touched by the gain
            assertEquals(0f, m[15], 0f)
            assertEquals(1f, m[18], 0f)
        }
    }

    @Test
    fun `monochrome color matrix reads its luminance weights from setSaturation zero`() {
        val saturation = ColorMatrix().apply { setSaturation(0f) }
        val lr = saturation.array[0]
        val lg = saturation.array[1]
        val lb = saturation.array[2]
        // Luminance weights of the platform matrix must sum to one (guards a broken JVM shim)
        assertEquals(1f, lr + lg + lb, 1e-4f)
        val k = MONOCHROME_CHROMA_GAIN
        val neutral = 1.12f - k
        val m = buildOpenLauncherMonochromeColorMatrix().array
        assertEquals(neutral * lr + k, m[0], 1e-6f)
        assertEquals(neutral * lg, m[1], 1e-6f)
        assertEquals(neutral * lb, m[2], 1e-6f)
        assertEquals(neutral * lr, m[5], 1e-6f)
        assertEquals(neutral * lg + k, m[6], 1e-6f)
        assertEquals(neutral * lb, m[7], 1e-6f)
        assertEquals(neutral * lr, m[10], 1e-6f)
        assertEquals(neutral * lg, m[11], 1e-6f)
        assertEquals(neutral * lb + k, m[12], 1e-6f)
    }

    /** Applies an ARGB colour to the RGB rows of [matrix] and returns the unclamped channels. */
    private fun applyMatrixToRgb(matrix: FloatArray, argb: Int): FloatArray {
        val r = ((argb shr 16) and 0xFF).toFloat()
        val g = ((argb shr 8) and 0xFF).toFloat()
        val b = (argb and 0xFF).toFloat()
        return FloatArray(3) { row ->
            val base = row * 5
            matrix[base] * r + matrix[base + 1] * g + matrix[base + 2] * b + matrix[base + 4]
        }
    }

    /** Same as [applyMatrixToRgb], rounded and clamped to the 0..255 byte range. */
    private fun clampMatrixToRgb(matrix: FloatArray, argb: Int): IntArray =
        applyMatrixToRgb(matrix, argb).map { it.roundToInt().coerceIn(0, 255) }.toIntArray()

    @Test
    fun `startListening and stopListening reference-count across overlapping activities`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertFalse(manager.isHostListening())

        manager.startListening()
        assertTrue(manager.isHostListening())

        manager.startListening()
        assertTrue(manager.isHostListening())

        manager.stopListening()
        assertTrue(manager.isHostListening())

        manager.stopListening()
        assertFalse(manager.isHostListening())

        // Extra stop does not underflow
        manager.stopListening()
        assertFalse(manager.isHostListening())
    }

    @Test
    fun `shouldApplyHostViewTheme deduplicates repeated theme state and triggers on toggle`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewTheme(33, monochrome = true))
        assertFalse(manager.shouldApplyHostViewTheme(33, monochrome = true))
        assertTrue(manager.shouldApplyHostViewTheme(33, monochrome = false))
        assertFalse(manager.shouldApplyHostViewTheme(33, monochrome = false))
    }

    @Test
    fun `detachHostViewFromContainer and attachHostViewToContainer restore released host view`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val container = FrameLayout(context)
        val hostView = manager.getOrCreateHostView(101, info, detachFromExistingParent = false) as OpenLauncherAppWidgetHostView
        hostView.onLongPressWidget = {}

        manager.attachHostViewToContainer(container, hostView)
        assertSame(container, hostView.parent)
        assertEquals(1, container.childCount)

        // Simulates Compose AndroidView onRelease on deactivation
        manager.detachHostViewFromContainer(container)
        assertNull(hostView.parent)
        assertEquals(0, container.childCount)
        assertNull(hostView.onLongPressWidget)

        // Simulates Compose AndroidView update() on reactivation (factory does not rerun)
        val cachedView = manager.getOrCreateHostView(101, info, detachFromExistingParent = false)
        assertSame(hostView, cachedView)
        manager.attachHostViewToContainer(container, cachedView)
        assertSame(container, hostView.parent)
        assertEquals(1, container.childCount)
    }

    @Test
    fun `detachHostViewFromContainer on old container preserves view already moved to new container`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val oldContainer = FrameLayout(context)
        val newContainer = FrameLayout(context)
        val hostView = manager.getOrCreateHostView(102, info, detachFromExistingParent = false) as OpenLauncherAppWidgetHostView

        manager.attachHostViewToContainer(oldContainer, hostView)
        manager.attachHostViewToContainer(newContainer, hostView)
        var longPressCalls = 0
        hostView.onLongPressWidget = { longPressCalls += 1 }

        manager.detachHostViewFromContainer(oldContainer)

        assertSame(newContainer, hostView.parent)
        assertEquals(0, oldContainer.childCount)
        assertEquals(1, newContainer.childCount)
        hostView.onLongPressWidget?.invoke()
        assertEquals(1, longPressCalls)
    }

    @Test
    fun `attachHostViewToContainer is an idempotent no-op when already attached`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val info = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.clock", "com.clock.ClockWidget")
        }
        val container = FrameLayout(context)
        val hostView = manager.getOrCreateHostView(103, info, detachFromExistingParent = false)

        manager.attachHostViewToContainer(container, hostView)
        manager.attachHostViewToContainer(container, hostView)

        assertSame(container, hostView.parent)
        assertEquals(1, container.childCount)
    }

    @Test
    fun `unhandled ACTION_DOWN on non-clickable window-attached host view does not fire phantom longPress`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val hostView = OpenLauncherAppWidgetHostView(activity)
        activity.setContentView(hostView)
        hostView.layout(0, 0, 400, 300)
        var fired = false
        hostView.onLongPressWidget = { fired = true }

        val down = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 50f, 50f, 0)
        val handled = hostView.dispatchTouchEvent(down)
        down.recycle()
        assertFalse(handled)

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(
            Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong() + 200L)
        )
        assertFalse(fired)
    }

    @Test
    fun `horizontal rawX drag exceeding slop cancels pending longPress even if local x is unchanged`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val hostView = OpenLauncherAppWidgetHostView(activity).apply {
            isClickable = true
        }
        activity.setContentView(hostView)
        hostView.layout(0, 0, 400, 300)
        var fired = false
        hostView.onLongPressWidget = { fired = true }

        val slop = ViewConfiguration.get(activity).scaledTouchSlop.toFloat()
        val down = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 100f, 100f, 0)
        assertTrue(hostView.dispatchTouchEvent(down))
        down.recycle()

        // rawX changes by (slop + 20f) while offsetLocation keeps local ev.x at 100f
        val shift = slop + 20f
        val move = MotionEvent.obtain(0L, 16L, MotionEvent.ACTION_MOVE, 100f + shift, 100f, 0)
        move.offsetLocation(-shift, 0f)
        hostView.dispatchTouchEvent(move)
        move.recycle()

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(
            Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong() + 200L)
        )
        assertFalse(fired)
    }

    @Test
    fun `stationary hold on clickable window-attached host view fires onLongPressWidget once`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val hostView = OpenLauncherAppWidgetHostView(activity).apply {
            isClickable = true
        }
        activity.setContentView(hostView)
        hostView.layout(0, 0, 400, 300)
        var fireCount = 0
        hostView.onLongPressWidget = { fireCount += 1 }

        val down = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 100f, 100f, 0)
        assertTrue(hostView.dispatchTouchEvent(down))
        down.recycle()

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(
            Duration.ofMillis(ViewConfiguration.getLongPressTimeout().toLong() + 200L)
        )
        assertEquals(1, fireCount)
    }

    @Test
    fun `buildWidgetSizeOptions populates bounds and includes SizeF list on API 31+`() {
        val legacy = buildWidgetSizeOptions(widthDp = 300, heightDp = 180, sdkInt = Build.VERSION_CODES.R)
        assertEquals(
            AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
            legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY),
        )
        assertEquals(300, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH))
        assertEquals(180, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
        assertEquals(300, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH))
        assertEquals(180, legacy.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))
        assertFalse(legacy.containsKey(AppWidgetManager.OPTION_APPWIDGET_SIZES))

        val modern = buildWidgetSizeOptions(widthDp = 0, heightDp = -10, sdkInt = Build.VERSION_CODES.S)
        assertEquals(1, modern.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH))
        assertEquals(1, modern.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
        @Suppress("DEPRECATION")
        val sizes = modern.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        assertEquals(listOf(SizeF(1f, 1f)), sizes)
    }

    @Test
    fun `setAppWidget clears platform padding on host view`() {
        val context = RuntimeEnvironment.getApplication()
        val hostView = OpenLauncherAppWidgetHostView(context)
        hostView.setPadding(24, 16, 24, 16)

        hostView.setAppWidget(42, null)

        assertEquals(0, hostView.paddingLeft)
        assertEquals(0, hostView.paddingTop)
        assertEquals(0, hostView.paddingRight)
        assertEquals(0, hostView.paddingBottom)
    }

    @Test
    fun `clampWidgetCornerRadiusDp preserves Auto and clamps custom values`() {
        assertEquals(WIDGET_CORNER_RADIUS_AUTO, clampWidgetCornerRadiusDp(-1))
        assertEquals(WIDGET_CORNER_RADIUS_AUTO, clampWidgetCornerRadiusDp(-12))
        assertEquals(0, clampWidgetCornerRadiusDp(0))
        assertEquals(24, clampWidgetCornerRadiusDp(24))
        assertEquals(32, clampWidgetCornerRadiusDp(48))
    }

    @Test
    fun `resolveWidgetCornerRadius follows system radius in Auto and clamps custom dp`() {
        assertEquals(28, resolveWidgetCornerRadiusDp(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = 56f, density = 2f))
        assertEquals(DEFAULT_WIDGET_CORNER_RADIUS_DP, resolveWidgetCornerRadiusDp(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = null, density = 2f))
        assertEquals(16, resolveWidgetCornerRadiusDp(16, systemRadiusPx = 56f, density = 2f))

        assertEquals(56f, resolveWidgetCornerRadiusPx(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = 56f, density = 2f), 0.01f)
        assertEquals(48f, resolveWidgetCornerRadiusPx(WIDGET_CORNER_RADIUS_AUTO, systemRadiusPx = null, density = 2f), 0.01f)
        assertEquals(0f, resolveWidgetCornerRadiusPx(0, systemRadiusPx = 56f, density = 2f), 0.01f)
        assertEquals(20f, resolveWidgetCornerRadiusPx(16, systemRadiusPx = 56f, density = 2f, maxRadiusPx = 20f), 0.01f)
    }

    @Test
    fun `findWidgetBackgroundView and computeWidgetRoundedRect handle inset background, single wrapper, siblings and empty host`() {
        val context = RuntimeEnvironment.getApplication()

        // 1. Padded parent containing android.R.id.background view -> returns inset rect
        val hostWithBg = OpenLauncherAppWidgetHostView(context)
        val insetBg = View(context).apply { id = android.R.id.background }
        hostWithBg.addView(insetBg)
        hostWithBg.layout(0, 0, 400, 200)
        insetBg.layout(16, 12, 384, 188)

        val bgView = findWidgetBackgroundView(hostWithBg)
        assertSame(insetBg, bgView)
        val insetRect = Rect()
        computeWidgetRoundedRect(hostWithBg, bgView, insetRect)
        assertEquals(Rect(16, 12, 384, 188), insetRect)

        // 2. Transparent wrapper descending to single visible child
        val hostWithWrapper = OpenLauncherAppWidgetHostView(context)
        val wrapper = FrameLayout(context)
        val innerCard = FrameLayout(context).apply { background = ColorDrawable(Color.DKGRAY) }
        wrapper.addView(innerCard)
        hostWithWrapper.addView(wrapper)
        hostWithWrapper.layout(0, 0, 400, 200)
        wrapper.layout(0, 0, 400, 200)
        innerCard.layout(20, 10, 380, 190)

        val foundCard = findWidgetBackgroundView(hostWithWrapper)
        assertSame(innerCard, foundCard)
        val cardRect = Rect()
        computeWidgetRoundedRect(hostWithWrapper, foundCard, cardRect)
        assertEquals(Rect(20, 10, 380, 190), cardRect)

        // 3. Multiple visible siblings inside host -> does not crop siblings, uses full host rect
        val hostWithSiblings = OpenLauncherAppWidgetHostView(context)
        val leftTile = View(context)
        val rightTile = View(context)
        hostWithSiblings.addView(leftTile)
        hostWithSiblings.addView(rightTile)
        hostWithSiblings.layout(0, 0, 400, 200)
        leftTile.layout(0, 0, 190, 200)
        rightTile.layout(210, 0, 400, 200)

        assertNull(findWidgetBackgroundView(hostWithSiblings))
        val siblingRect = Rect()
        computeWidgetRoundedRect(hostWithSiblings, null, siblingRect)
        assertEquals(Rect(0, 0, 400, 200), siblingRect)

        // 4. Empty host -> falls back to full host bounds
        val emptyHost = OpenLauncherAppWidgetHostView(context)
        emptyHost.layout(0, 0, 320, 160)
        assertNull(findWidgetBackgroundView(emptyHost))
        val emptyRect = Rect()
        computeWidgetRoundedRect(emptyHost, null, emptyRect)
        assertEquals(Rect(0, 0, 320, 160), emptyRect)
    }

    @Test
    @Config(sdk = [35])
    fun `OpenLauncherAppWidgetHostView setCornerRadiusDp toggles clipToOutline and rounded outline`() {
        val context = RuntimeEnvironment.getApplication()
        val hostView = OpenLauncherAppWidgetHostView(context)
        hostView.layout(0, 0, 400, 200)

        hostView.setCornerRadiusDp(18)
        assertTrue(hostView.clipToOutline)
        val outline = Outline()
        hostView.outlineProvider.getOutline(hostView, outline)
        val outRect = Rect()
        assertTrue(outline.getRect(outRect))
        assertEquals(Rect(0, 0, 400, 200), outRect)
        assertTrue(outline.radius > 0f)

        hostView.setCornerRadiusDp(0)
        assertFalse(hostView.clipToOutline)
    }

    @Test
    fun `shouldApplyHostViewCornerRadius deduplicates repeated values and detects changes`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewCornerRadius(44, WIDGET_CORNER_RADIUS_AUTO))
        assertFalse(manager.shouldApplyHostViewCornerRadius(44, -99))
        assertTrue(manager.shouldApplyHostViewCornerRadius(44, 16))
        assertFalse(manager.shouldApplyHostViewCornerRadius(44, 16))
        assertTrue(manager.shouldApplyHostViewCornerRadius(44, 0))
    }
}
