package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderCardPlacementTest {

    private val container = Size(1080f, 2400f)
    private val card = Size(1000f, 800f)
    private val topInset = 80f
    private val bottomInset = 60f
    private val gap = 24f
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
}
