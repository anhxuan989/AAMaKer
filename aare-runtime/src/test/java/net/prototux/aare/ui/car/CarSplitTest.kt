package net.prototux.aare.ui.car

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CarSplitTest {

    @Test
    fun dividerDimensionsStayCompactYetComfortableForTouch() {
        assertEquals(8.dp, SPLIT_DIVIDER_WIDTH)
        assertEquals(5.dp, SPLIT_HANDLE_THICKNESS)
        assertEquals(44.dp, SPLIT_HANDLE_LENGTH)
        assertTrue("Idle divider touch thickness should be comfortable", SPLIT_DIVIDER_TOUCH_THICKNESS >= 32.dp)
        assertTrue("Idle divider touch length should be generous without spanning whole screen", SPLIT_DIVIDER_TOUCH_LENGTH in 80.dp..140.dp)
        assertTrue("Resize grab radius should exceed idle touch thickness", SPLIT_RESIZE_GRAB_RADIUS > SPLIT_DIVIDER_TOUCH_THICKNESS)
    }

    @Test
    fun minPaneWidthAccountsForDividerSeam() {
        val total = 1008.dp
        val half = minPaneWidth(total, 0.5f)
        assertEquals(500.dp, half)
    }

    @Test
    fun clampDragRatioKeepsBothPanesUsable() {
        val total = 1008.dp
        assertEquals(190f / 1000f, clampDragRatio(total, 0.05f), 0.001f)
        assertEquals(810f / 1000f, clampDragRatio(total, 0.95f), 0.001f)
        assertEquals(0.5f, clampDragRatio(total, 0.5f), 0.001f)
    }

    @Test
    fun paneAtRoutesPointsOnEitherSideOfDividerCenter() {
        val total = 1008.dp
        assertEquals(CarPane.PRIMARY, paneAt(500.dp, total, 0.5f))
        assertEquals(CarPane.PRIMARY, paneAt(503.9.dp, total, 0.5f))
        assertEquals(CarPane.SECONDARY, paneAt(504.1.dp, total, 0.5f))
        assertEquals(CarPane.SECONDARY, paneAt(800.dp, total, 0.5f))
    }

    @Test
    fun snapSplitRatioClosesNearEdgesAndMagnetsToCenter() {
        assertEquals(0f, snapSplitRatio(0.10f), 0.001f)
        assertEquals(1f, snapSplitRatio(0.90f), 0.001f)
        assertEquals(0.5f, snapSplitRatio(0.48f), 0.001f)
        assertEquals(0.5f, snapSplitRatio(0.52f), 0.001f)
        assertEquals(0.35f, snapSplitRatio(0.35f), 0.001f)
    }
}
