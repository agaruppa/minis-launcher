package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderCardPlacementTest {

    private val container = Size(1080f, 2400f)
    private val card = Size(1000f, 800f)
    private val topInset = 80f
    private val bottomInset = 60f
    private val gap = 24f

    /** Vertical margin, in px: the 16 dp [FolderCardMargin] at the test density. */
    private val margin = 40f

    private fun place(anchor: Rect?) = placeFolderCard(
        anchor = anchor,
        containerSize = container,
        cardSize = card,
        topInset = topInset,
        bottomInset = bottomInset,
        gap = gap,
        margin = margin,
    )

    @Test
    fun `card opens below the row when there is room`() {
        val anchor = Rect(100f, 600f, 500f, 760f)
        val offset = place(anchor)
        assertEquals(anchor.bottom + gap, offset.y, 0.01f)
        // Horizontally centred in the container.
        assertEquals((container.width - card.width) / 2f, offset.x, 0.01f)
    }

    @Test
    fun `card flips above the row when it does not fit below`() {
        val anchor = Rect(100f, 1700f, 500f, 1860f)
        val offset = place(anchor)
        assertEquals(anchor.top - gap - card.height, offset.y, 0.01f)
    }

    @Test
    fun `card is clamped inside the safe area when neither side fits`() {
        // Container is too short for below/above: clamp to the bottom safe limit.
        val shortContainer = Size(1080f, 1200f)
        val anchor = Rect(100f, 500f, 500f, 660f)
        val offset = placeFolderCard(
            anchor = anchor,
            containerSize = shortContainer,
            cardSize = card,
            topInset = topInset,
            bottomInset = bottomInset,
            gap = gap,
            margin = margin,
        )
        val bottomLimit = shortContainer.height - bottomInset - margin
        assertEquals(bottomLimit - card.height, offset.y, 0.01f)
        assert(offset.y >= topInset + margin - 0.01f)
    }

    @Test
    fun `card never starts above the top inset plus margin`() {
        val anchor = Rect(100f, 100f, 500f, 200f)
        val tallCard = Size(1000f, 2300f)
        val offset = placeFolderCard(
            anchor = anchor,
            containerSize = container,
            cardSize = tallCard,
            topInset = topInset,
            bottomInset = bottomInset,
            gap = gap,
            margin = margin,
        )
        assertEquals(topInset + margin, offset.y, 0.01f)
    }

    @Test
    fun `missing anchor centres the card horizontally and vertically`() {
        val offset = place(null)
        assertEquals((container.width - card.width) / 2f, offset.x, 0.01f)
        assertEquals((container.height - card.height) / 2f, offset.y, 0.01f)
    }

    @Test
    fun `side margin keeps a card built from the side inset centred`() {
        // 1080 px screen, 40 dp inset on both sides -> card is 1000 px wide and sits at x = 40.
        val offset = placeFolderCard(
            anchor = Rect(100f, 600f, 500f, 760f),
            containerSize = container,
            cardSize = Size(1000f, 800f),
            topInset = topInset,
            bottomInset = bottomInset,
            gap = gap,
            margin = margin,
            sideMargin = 40f,
        )
        assertEquals(40f, offset.x, 0.01f)
    }

    @Test
    fun `side margin of the narrowest inset still centres the card`() {
        // Inset 8 dp -> card 1064 px wide in a 1080 px container, 8 px on each side.
        val offset = placeFolderCard(
            anchor = Rect(100f, 600f, 500f, 760f),
            containerSize = container,
            cardSize = Size(1064f, 800f),
            topInset = topInset,
            bottomInset = bottomInset,
            gap = gap,
            margin = margin,
            sideMargin = 8f,
        )
        assertEquals(8f, offset.x, 0.01f)
    }

    @Test
    fun `side margin of the widest inset still centres the card`() {
        // Inset 120 dp -> card 840 px wide in a 1080 px container, 120 px on each side.
        val offset = placeFolderCard(
            anchor = Rect(100f, 600f, 500f, 760f),
            containerSize = container,
            cardSize = Size(840f, 800f),
            topInset = topInset,
            bottomInset = bottomInset,
            gap = gap,
            margin = margin,
            sideMargin = 120f,
        )
        assertEquals(120f, offset.x, 0.01f)
    }

    @Test
    fun `card narrower than the container is horizontally centred`() {
        val wideContainer = Size(1400f, 2400f)
        val offset = placeFolderCard(
            anchor = Rect(100f, 600f, 500f, 760f),
            containerSize = wideContainer,
            cardSize = Size(1100f, 800f),
            topInset = topInset,
            bottomInset = bottomInset,
            gap = gap,
            margin = margin,
        )
        assertEquals(150f, offset.x, 0.01f)
        assertEquals(Offset(150f, 784f).x, offset.x, 0.01f)
    }

    @Test
    fun `card width is the screen minus the side inset on both sides`() {
        // 360 dp phone with the default 40 dp inset -> 280 dp wide card.
        assertEquals(280f, folderCardWidth(360.dp, 40.dp).value, 0.01f)
    }

    @Test
    fun `card width follows the narrowest and widest side inset`() {
        // 8 dp inset: the card gets as wide as the 200 dp floor allows on a 360 dp screen.
        assertEquals(344f, folderCardWidth(360.dp, 8.dp).value, 0.01f)
        // 120 dp inset: 360 - 240 = 120, below the floor -> clamped to the 200 dp minimum.
        assertEquals(200f, folderCardWidth(360.dp, 120.dp).value, 0.01f)
    }

    @Test
    fun `card width never exceeds the max width on a wide screen`() {
        // Tablet: the ceiling keeps the card from stretching across the whole display.
        assertEquals(400f, folderCardWidth(1200.dp, 40.dp).value, 0.01f)
        assertEquals(400f, folderCardWidth(1200.dp, 8.dp).value, 0.01f)
    }
}
