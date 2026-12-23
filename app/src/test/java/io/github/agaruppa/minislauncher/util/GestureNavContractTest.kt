package io.github.agaruppa.minislauncher.util

import android.content.ComponentName
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.os.UserHandle
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class GestureNavContractTest {

    private fun homeIntentWithContract(
        component: ComponentName? = ComponentName("com.example.app", "com.example.app.MainActivity"),
        user: UserHandle? = Process.myUserHandle(),
        withCallback: Boolean = true,
    ): Intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_HOME)
        putExtra(
            GestureNavContract.EXTRA_CONTRACT,
            Bundle().apply {
                if (component != null) putParcelable(Intent.EXTRA_COMPONENT_NAME, component)
                if (user != null) putParcelable(Intent.EXTRA_USER, user)
                if (withCallback) {
                    val msg = Message.obtain().apply {
                        replyTo = Messenger(Handler(Looper.getMainLooper()))
                    }
                    putParcelable(GestureNavContract.EXTRA_REMOTE_CALLBACK, msg)
                }
            },
        )
    }

    @Test
    fun `fromIntent ignores non-HOME intents and missing contract extras`() {
        assertNull(GestureNavContract.fromIntent(Intent(Intent.ACTION_VIEW)))
        val homeNoExtra = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        assertNull(GestureNavContract.fromIntent(homeNoExtra))
        assertNull(GestureNavContract.fromIntent(homeIntentWithContract(withCallback = false)))
        assertNull(GestureNavContract.fromIntent(homeIntentWithContract(component = null)))
    }

    @Test
    fun `fromIntent parses valid contract and strips EXTRA_CONTRACT to prevent replay`() {
        val component = ComponentName("com.example.app", "com.example.app.MainActivity")
        val user = Process.myUserHandle()
        val intent = homeIntentWithContract(component = component, user = user, withCallback = true)

        val parsed = GestureNavContract.fromIntent(intent)
        assertNotNull(parsed)
        assertEquals(component, parsed!!.component)
        assertEquals(user, parsed.user)
        assertFalse(intent.hasExtra(GestureNavContract.EXTRA_CONTRACT))

        // Second parse on the same Intent must return null.
        assertNull(GestureNavContract.fromIntent(intent))
    }

    @Test
    fun `computeScreenBounds offsets window bounds by view window-to-screen delta`() {
        val screen = computeScreenBounds(
            boundsInWindow = Rect(24, 100, 120, 196),
            viewInWindowX = 0,
            viewInWindowY = 50,
            viewOnScreenX = 0,
            viewOnScreenY = 130,
        )
        assertEquals(Rect(24, 180, 120, 276), screen)
    }

    @Test
    fun `selectReturnTarget prefers exact component and direct icon over folder and ignores non-Home`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val attachedView = View(activity)
        activity.setContentView(attachedView)
        val detachedView = View(RuntimeEnvironment.getApplication())

        val user = Process.myUserHandle()
        val targetComp = ComponentName("com.pkg", "com.pkg.MainActivity")
        val otherComp = ComponentName("com.pkg", "com.pkg.AliasActivity")

        val drawerExact = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = listOf(targetComp),
            userHandle = user,
            isHomeSurface = false,
            isFolder = false,
            view = attachedView,
            boundsInWindow = Rect(0, 0, 100, 100),
        )
        val homeFolder = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = listOf(targetComp),
            userHandle = user,
            isHomeSurface = true,
            isFolder = true,
            view = attachedView,
            boundsInWindow = Rect(0, 100, 100, 200),
        )
        val homePackageOnly = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = listOf(otherComp),
            userHandle = user,
            isHomeSurface = true,
            isFolder = false,
            view = attachedView,
            boundsInWindow = Rect(0, 200, 100, 300),
        )
        val homeExactDetached = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = listOf(targetComp),
            userHandle = user,
            isHomeSurface = true,
            isFolder = false,
            view = detachedView,
            boundsInWindow = Rect(0, 300, 100, 400),
        )
        val homeExactAttached = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = listOf(targetComp),
            userHandle = user,
            isHomeSurface = true,
            isFolder = false,
            view = attachedView,
            boundsInWindow = Rect(0, 400, 100, 500),
        )

        val candidates = listOf(drawerExact, homeFolder, homePackageOnly, homeExactDetached)
        assertSame(homePackageOnly, selectReturnTarget(candidates, targetComp, user))
        assertSame(homeExactAttached, selectReturnTarget(candidates + homeExactAttached, targetComp, user))
        assertSame(homeFolder, selectReturnTarget(listOf(drawerExact, homeFolder), targetComp, user))
        assertNull(selectReturnTarget(listOf(drawerExact, homeExactDetached), targetComp, user))
    }

    @Test
    fun `selectLaunchTarget respects preferHome and skips folders or empty bounds`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val container = FrameLayout(activity)
        val view = View(activity)
        container.addView(view)
        activity.setContentView(container)

        val user = Process.myUserHandle()
        val folder = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = emptyList(),
            userHandle = user,
            isHomeSurface = true,
            isFolder = true,
            view = view,
            boundsInWindow = Rect(0, 0, 100, 100),
        )
        val homeIcon = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = emptyList(),
            userHandle = user,
            isHomeSurface = true,
            isFolder = false,
            view = view,
            boundsInWindow = Rect(0, 100, 100, 200),
        )
        val drawerIcon = IconBoundsTarget(
            appKeys = setOf("com.pkg|0"),
            components = emptyList(),
            userHandle = user,
            isHomeSurface = false,
            isFolder = false,
            view = view,
            boundsInWindow = Rect(0, 200, 100, 300),
        )

        val targets = listOf(folder, homeIcon, drawerIcon)
        assertSame(homeIcon, selectLaunchTarget(targets, "com.pkg|0", preferHome = true))
        assertSame(drawerIcon, selectLaunchTarget(targets, "com.pkg|0", preferHome = false))
        assertSame(drawerIcon, selectLaunchTarget(listOf(folder, drawerIcon), "com.pkg|0", preferHome = true))
        assertNull(selectLaunchTarget(listOf(folder), "com.pkg|0", preferHome = true))
    }
}
