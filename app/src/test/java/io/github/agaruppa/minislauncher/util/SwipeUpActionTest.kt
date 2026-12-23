package io.github.agaruppa.minislauncher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SwipeUpActionTest {

    @Test
    fun `fromStorageValue and toStorageValue round-trip the swipe up actions`() {
        assertEquals(HomeSwipeUpAction.Default, HomeSwipeUpAction.fromStorageValue(null))
        assertEquals(HomeSwipeUpAction.Default, HomeSwipeUpAction.fromStorageValue(""))
        assertEquals(HomeSwipeUpAction.Default, HomeSwipeUpAction.fromStorageValue("   "))
        assertEquals(HomeSwipeUpAction.Default, HomeSwipeUpAction.fromStorageValue("invalid_value"))
        assertEquals(null, HomeSwipeUpAction.Default.toStorageValue())

        assertEquals(HomeSwipeUpAction.Recents, HomeSwipeUpAction.fromStorageValue("recents"))
        assertEquals("recents", HomeSwipeUpAction.Recents.toStorageValue())

        assertEquals(HomeSwipeUpAction.Search, HomeSwipeUpAction.fromStorageValue("search"))
        assertEquals("search", HomeSwipeUpAction.Search.toStorageValue())

        assertEquals(HomeSwipeUpAction.None, HomeSwipeUpAction.fromStorageValue("none"))
        assertEquals("none", HomeSwipeUpAction.None.toStorageValue())
    }

    @Test
    fun `recents opens the task switcher when the accessibility service is on`() {
        for (action in listOf(HomeSwipeUpAction.Default, HomeSwipeUpAction.Recents)) {
            for (dismissed in listOf(false, true)) {
                assertEquals(
                    SwipeUpOutcome.OPEN_RECENTS,
                    resolveSwipeUpOutcome(action, accessibilityEnabled = true, recentsDialogDismissed = dismissed),
                )
            }
        }
    }

    @Test
    fun `recents explains itself once and then falls back to search when the service is off`() {
        for (action in listOf(HomeSwipeUpAction.Default, HomeSwipeUpAction.Recents)) {
            assertEquals(
                SwipeUpOutcome.SHOW_RECENTS_DIALOG,
                resolveSwipeUpOutcome(action, accessibilityEnabled = false, recentsDialogDismissed = false),
            )
            assertEquals(
                SwipeUpOutcome.OPEN_SEARCH,
                resolveSwipeUpOutcome(action, accessibilityEnabled = false, recentsDialogDismissed = true),
            )
        }
    }

    @Test
    fun `search always opens search and off never does anything`() {
        for (enabled in listOf(false, true)) {
            for (dismissed in listOf(false, true)) {
                assertEquals(
                    SwipeUpOutcome.OPEN_SEARCH,
                    resolveSwipeUpOutcome(HomeSwipeUpAction.Search, enabled, dismissed),
                )
                assertEquals(
                    SwipeUpOutcome.NOTHING,
                    resolveSwipeUpOutcome(HomeSwipeUpAction.None, enabled, dismissed),
                )
            }
        }
    }
}
