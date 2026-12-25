package io.github.agaruppa.minislauncher.data.widget

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.widget.FrameLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The overflow policy of the home-screen widget host: which packages may draw outside the widget
 * box, and that the clipping flags of the host view and its container chain follow that choice.
 */
@RunWith(RobolectricTestRunner::class)
class WidgetOverflowPolicyTest {

    /** Stand-in for the Compose root view, whose class name ends with `AndroidComposeView`. */
    private class AndroidComposeView(context: Context) : FrameLayout(context)

    @Test
    fun `widgetAllowsOverflow accepts only the allowlisted package`() {
        assertTrue(widgetAllowsOverflow("io.github.agaruppa.minisweather"))
        assertFalse(widgetAllowsOverflow("com.example.weather"))
        assertFalse(widgetAllowsOverflow("io.github.agaruppa.minisweather.extra"))
        assertFalse(widgetAllowsOverflow("io.github.agaruppa.minislauncher"))
        assertFalse(widgetAllowsOverflow(null as String?))
    }

    @Test
    fun `widgetAllowsOverflow reads the provider package of the widget info`() {
        val weather = AppWidgetProviderInfo().apply {
            provider = ComponentName(
                "io.github.agaruppa.minisweather",
                "io.github.agaruppa.minisweather.widget.WeatherWidget",
            )
        }
        val clock = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.android.deskclock", "com.android.deskclock.Clock")
        }
        assertTrue(widgetAllowsOverflow(weather))
        assertFalse(widgetAllowsOverflow(clock))
        assertFalse(widgetAllowsOverflow(null as AppWidgetProviderInfo?))
    }

    @Test
    fun `applyWidgetOverflowPolicy turns clipping off on the host view and its containers`() {
        val context = RuntimeEnvironment.getApplication()
        val outer = FrameLayout(context)
        val container = FrameLayout(context)
        val hostView = FrameLayout(context)
        container.addView(hostView)
        outer.addView(container)

        val changed = applyWidgetOverflowPolicy(hostView, allowOverflow = true)
        assertTrue(changed > 0)
        for (view in listOf<android.view.ViewGroup>(hostView, container, outer)) {
            assertFalse(view.clipChildren)
            assertFalse(view.clipToPadding)
            assertEquals(WIDGET_OVERFLOW_TRANSLATION_Z, view.translationZ, 0f)
        }

        // Second call is a no-op: the policy is already in place.
        assertEquals(0, applyWidgetOverflowPolicy(hostView, allowOverflow = true))

        // Every other package keeps the stock clipping.
        val restored = applyWidgetOverflowPolicy(hostView, allowOverflow = false)
        assertTrue(restored > 0)
        for (view in listOf<android.view.ViewGroup>(hostView, container, outer)) {
            assertTrue(view.clipChildren)
            assertTrue(view.clipToPadding)
            assertEquals(0f, view.translationZ, 0f)
        }
    }

    @Test
    fun `applyWidgetOverflowPolicy stops before the Compose root view`() {
        val context = RuntimeEnvironment.getApplication()
        val composeRoot = AndroidComposeView(context)
        val container = FrameLayout(context)
        val hostView = FrameLayout(context)
        container.addView(hostView)
        composeRoot.addView(container)

        applyWidgetOverflowPolicy(hostView, allowOverflow = true)

        assertFalse(hostView.clipChildren)
        assertFalse(container.clipChildren)
        // The Compose root keeps its own clipping and Z order.
        assertTrue(composeRoot.clipChildren)
        assertTrue(composeRoot.clipToPadding)
        assertEquals(0f, composeRoot.translationZ, 0f)
        assertTrue(isComposeRootView(composeRoot))
        assertFalse(isComposeRootView(container))
    }

    @Test
    fun `applyWidgetOverflowPolicy walks the Compose interop wrappers up to the depth limit`() {
        val context = RuntimeEnvironment.getApplication()
        val composeRoot = AndroidComposeView(context)
        val viewsHandler = FrameLayout(context)
        val viewHolder = FrameLayout(context)
        val container = FrameLayout(context)
        val hostView = FrameLayout(context)
        container.addView(hostView)
        viewHolder.addView(container)
        viewsHandler.addView(viewHolder)
        composeRoot.addView(viewsHandler)

        assertEquals(3, WIDGET_OVERFLOW_MAX_ANCESTORS)
        applyWidgetOverflowPolicy(hostView, allowOverflow = true)

        for (view in listOf<android.view.ViewGroup>(hostView, container, viewHolder, viewsHandler)) {
            assertFalse(view.clipChildren)
            assertFalse(view.clipToPadding)
        }
        assertTrue(composeRoot.clipChildren)
    }

    @Test
    @Config(sdk = [35])
    fun `host view keeps overflow across corner radius and drops the outline clip`() {
        val context = RuntimeEnvironment.getApplication()
        val hostView = OpenLauncherAppWidgetHostView(context)
        hostView.layout(0, 0, 400, 200)
        hostView.setCornerRadiusDp(18)
        assertTrue(hostView.clipToOutline)

        hostView.setWidgetOverflowAllowed(true)
        assertTrue(hostView.isWidgetOverflowAllowed)
        assertFalse(hostView.clipToOutline)
        assertFalse(hostView.clipChildren)
        assertFalse(hostView.clipToPadding)
        assertEquals(WIDGET_OVERFLOW_TRANSLATION_Z, hostView.translationZ, 0f)

        // A rebind and a resize re-apply the policy instead of resetting it.
        hostView.setAppWidget(7, null)
        assertTrue(hostView.isWidgetOverflowAllowed)
        assertFalse(hostView.clipChildren)
        hostView.layout(0, 0, 300, 150)
        assertFalse(hostView.clipChildren)
        assertFalse(hostView.clipToOutline)

        hostView.setWidgetOverflowAllowed(false)
        assertFalse(hostView.isWidgetOverflowAllowed)
        assertTrue(hostView.clipChildren)
        assertTrue(hostView.clipToPadding)
        assertEquals(0f, hostView.translationZ, 0f)
        assertTrue(hostView.clipToOutline)
    }

    @Test
    @Config(sdk = [35])
    fun `host view ignores clip bounds on Android 12+ while overflow is allowed`() {
        val context = RuntimeEnvironment.getApplication()
        val hostView = OpenLauncherAppWidgetHostView(context)
        hostView.layout(0, 0, 400, 200)

        hostView.setWidgetOverflowAllowed(true)
        hostView.clipBounds = Rect(0, 0, 100, 100)
        assertNull(hostView.clipBounds)

        hostView.setWidgetOverflowAllowed(false)
        hostView.clipBounds = Rect(0, 0, 100, 100)
        assertEquals(Rect(0, 0, 100, 100), hostView.clipBounds)
    }

    @Test
    fun `applyHostViewOverflow allows the weather widget and clips every other package`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = HomeWidgetHostManager(context)
        val weatherInfo = AppWidgetProviderInfo().apply {
            provider = ComponentName(
                "io.github.agaruppa.minisweather",
                "io.github.agaruppa.minisweather.widget.WeatherWidget",
            )
        }
        val clockInfo = AppWidgetProviderInfo().apply {
            provider = ComponentName("com.android.deskclock", "com.android.deskclock.Clock")
        }

        val weatherView =
            manager.getOrCreateHostView(201, weatherInfo, detachFromExistingParent = false) as OpenLauncherAppWidgetHostView
        val clockView =
            manager.getOrCreateHostView(202, clockInfo, detachFromExistingParent = false) as OpenLauncherAppWidgetHostView
        val container = FrameLayout(context)
        manager.attachHostViewToContainer(container, weatherView)

        assertTrue(weatherView.isWidgetOverflowAllowed)
        assertFalse(weatherView.clipChildren)
        // The container only joins the chain once the host view is attached and laid out, so the
        // policy is re-applied on attach/layout instead of being lost.
        weatherView.layout(0, 0, 200, 120)
        assertFalse(container.clipChildren)
        assertFalse(container.clipToPadding)
        assertFalse(clockView.isWidgetOverflowAllowed)
        assertTrue(clockView.clipChildren)

        // Re-applying for a non-allowlisted package restores the clipping on the same host view.
        manager.applyHostViewOverflow(weatherView, "com.example.other")
        assertFalse(weatherView.isWidgetOverflowAllowed)
        assertTrue(weatherView.clipChildren)
        assertTrue(container.clipChildren)
    }
}
