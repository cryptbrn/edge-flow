package id.my.cryptbrn.edgeflow.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonesTest {
    private val screen = ScreenInfo(
        width = 1080,
        height = 2400,
        density = 3f,
        insetTop = 90,
        insetBottom = 126,
    )

    private val edges = Edge.entries.toList()

    @Test
    fun everyZoneSitsAgainstItsEdgeAndInsideTheScreen() {
        for (edge in edges) {
            for (location in intArrayOf(0, 25, 50, 75, 100)) {
                for (size in intArrayOf(0, 60, 100)) {
                    val trigger = TriggerConfig(edge = edge, location = location, size = size)
                    val rect = Zones.zoneRect(edge, trigger, screen)
                    val area = Zones.usableArea(screen)
                    assertTrue("$edge $location $size", rect.left >= area.left)
                    assertTrue("$edge $location $size", rect.top >= area.top)
                    assertTrue("$edge $location $size", rect.right <= area.right)
                    assertTrue("$edge $location $size", rect.bottom <= area.bottom)
                    if (edge == Edge.Bottom) {
                        assertEquals("$edge $location $size", area.bottom, rect.bottom)
                    }
                    if (edge == Edge.Top) {
                        assertEquals("$edge $location $size", area.top, rect.top)
                    }
                    if (edge == Edge.Left) {
                        assertEquals("$edge $location $size", area.left, rect.left)
                    }
                    if (edge == Edge.Right) {
                        assertEquals("$edge $location $size", area.right, rect.right)
                    }
                }
            }
        }
    }

    @Test
    fun locationZeroAndHundredSitAtTheEndsOfTheEdge() {
        val left = TriggerConfig(edge = Edge.Left, size = Zones.MIN_SIZE)
        val reach = Zones.reachableArea(screen)
        assertEquals(reach.top, Zones.zoneRect(Edge.Left, left.copy(location = 0), screen).top)
        assertEquals(reach.bottom, Zones.zoneRect(Edge.Left, left.copy(location = 100), screen).bottom)

        val bottom = TriggerConfig(edge = Edge.Bottom, size = Zones.MIN_SIZE)
        assertEquals(reach.left, Zones.zoneRect(Edge.Bottom, bottom.copy(location = 0), screen).left)
        assertEquals(reach.right, Zones.zoneRect(Edge.Bottom, bottom.copy(location = 100), screen).right)
    }

    @Test
    fun aZoneNeverRunsIntoTheCorners() {
        for (edge in edges) {
            val rect = Zones.zoneRect(edge, TriggerConfig(edge = edge, size = 100), screen)
            if (edge.isHorizontal()) {
                assertEquals(screen.dp(Zones.SIDE_MARGIN_DP), rect.left)
                assertEquals(screen.width - screen.dp(Zones.SIDE_MARGIN_DP), rect.right)
            } else {
                assertEquals(screen.insetTop + screen.dp(Zones.BAR_MARGIN_DP), rect.top)
                assertEquals(screen.height - screen.insetBottom - screen.dp(Zones.BAR_MARGIN_DP), rect.bottom)
            }
        }
    }

    @Test
    fun theKeyboardLiftsTheBottomZoneAndShortensTheSideZones() {
        val withKeyboard = screen.copy(keyboardTop = 1400)
        val bottom = Zones.zoneRect(Edge.Bottom, TriggerConfig(edge = Edge.Bottom), withKeyboard)
        assertEquals(1400, bottom.bottom)
        val left = Zones.zoneRect(Edge.Left, TriggerConfig(edge = Edge.Left), withKeyboard)
        assertEquals(1400 - screen.dp(Zones.BAR_MARGIN_DP), left.bottom)
    }

    @Test
    fun theThicknessSetsHowFarTheZoneReachesInwards() {
        val thin = Zones.zoneRect(Edge.Left, TriggerConfig(edge = Edge.Left, thickness = 4), screen)
        val thick = Zones.zoneRect(Edge.Left, TriggerConfig(edge = Edge.Left, thickness = 36), screen)
        assertEquals(12, thin.width)
        assertEquals(108, thick.width)
    }

    @Test
    fun slidersOutsideTheirRangeAreClamped() {
        assertEquals(Zones.MAX_THICKNESS.toFloat(), Zones.thicknessDp(99))
        assertEquals(Zones.MIN_THICKNESS.toFloat(), Zones.thicknessDp(0))
        assertEquals(1f, Zones.lengthShare(250))
        assertEquals(0, Zones.alpha(-5))
        assertEquals(255, Zones.alpha(140))
        assertEquals(1.5f, Zones.scaleFactor(999))
    }

    @Test
    fun aTouchLandsInTheRightZone() {
        val trigger = TriggerConfig(
            edge = Edge.Bottom,
            segments = listOf(Segment(), Segment(), Segment()),
        )
        assertEquals(0, trigger.segmentAt(offset = 0f, zoneLength = 300))
        assertEquals(0, trigger.segmentAt(offset = 99f, zoneLength = 300))
        assertEquals(1, trigger.segmentAt(offset = 100f, zoneLength = 300))
        assertEquals(2, trigger.segmentAt(offset = 299f, zoneLength = 300))
        assertEquals(2, trigger.segmentAt(offset = 500f, zoneLength = 300))
    }
}
