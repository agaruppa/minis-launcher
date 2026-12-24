package io.github.agaruppa.minislauncher.ui.home

import android.os.Process
import io.github.agaruppa.minislauncher.data.model.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class QuickChipFilterTest {

    private val userHandle = Process.myUserHandle()

    private fun appInfo(
        label: String,
        pkg: String,
        serial: Long = 0L,
        privateSpace: Boolean = false,
    ) = AppInfo(
        appLabel = label,
        packageName = pkg,
        activityClassName = "$pkg.MainActivity",
        userHandle = userHandle,
        userSerialNumber = serial,
        isPrivateSpace = privateSpace,
    )

    @Test
    fun `empty query offers every app including Cyrillic and labels after 40 Latin ones`() {
        val latin = (1..45).map { appInfo(label = "App$it", pkg = "com.app$it") }
        val cyrillic = listOf(
            appInfo(label = "Дом", pkg = "com.dom.app"),
            appInfo(label = "Лончер", pkg = "com.launcher.app"),
        )
        val all = latin + cyrillic

        val result = filterQuickChipApps(all, emptySet(), "")

        assertEquals(all.size, result.size)
        assertTrue(result.any { it.appLabel == "Дом" })
        assertTrue(result.any { it.appLabel == "Лончер" })
    }

    @Test
    fun `Cyrillic query finds Cyrillic app`() {
        val all = listOf(
            appInfo(label = "App1", pkg = "com.app1"),
            appInfo(label = "Дом", pkg = "com.dom.app"),
            appInfo(label = "Лончер", pkg = "com.launcher.app"),
        )

        assertEquals(listOf("Дом"), filterQuickChipApps(all, emptySet(), "дом").map { it.appLabel })
        assertEquals(listOf("Дом"), filterQuickChipApps(all, emptySet(), "ДОМ").map { it.appLabel })
        assertEquals(listOf("Лончер"), filterQuickChipApps(all, emptySet(), "  лонч ").map { it.appLabel })
        assertTrue(filterQuickChipApps(all, emptySet(), "нетакого").isEmpty())
    }

    @Test
    fun `private space apps and already pinned apps are excluded`() {
        val dom = appInfo(label = "Дом", pkg = "com.dom.app")
        val secret = appInfo(label = "Секрет", pkg = "com.secret.app", privateSpace = true)
        val pinned = appInfo(label = "Лончер", pkg = "com.launcher.app")
        val all = listOf(dom, secret, pinned)

        val result = filterQuickChipApps(all, setOf("app:${pinned.appKey}"), "")

        assertEquals(listOf("Дом"), result.map { it.appLabel })
    }
}
