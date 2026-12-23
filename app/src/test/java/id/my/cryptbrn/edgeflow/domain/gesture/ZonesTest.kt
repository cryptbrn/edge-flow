package id.my.cryptbrn.edgeflow.domain.gesture

import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonesTest {
    private val screen = ScreenInfo(
        width = 1080,
        height = 2436,
        density = 3f,
        clear = Edges(top = 90, bottom = 126),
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
                    assertTrue("$edge $location $size", rect.bottom <= screen.height)
                    if (edge == Edge.Bottom) {
                        assertEquals(
                            "$edge $location $size",
                            Zones.bottomEdge(screen, trigger),
                            rect.bottom,
                        )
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
        assertEquals(
            reach.bottom,
            Zones.zoneRect(Edge.Left, left.copy(location = 100), screen).bottom,
        )

        val bottom = TriggerConfig(edge = Edge.Bottom, size = Zones.MIN_SIZE)
        assertEquals(
            reach.left,
            Zones.zoneRect(Edge.Bottom, bottom.copy(location = 0), screen).left,
        )
        assertEquals(
            reach.right,
            Zones.zoneRect(Edge.Bottom, bottom.copy(location = 100), screen).right,
        )
    }

    @Test
    fun aZoneNeverRunsIntoTheCorners() {
        for (edge in edges) {
            val rect = Zones.zoneRect(edge, TriggerConfig(edge = edge, size = 100), screen)
            if (edge.isHorizontal()) {
                assertEquals(screen.dp(Zones.SIDE_MARGIN_DP), rect.left)
                assertEquals(screen.width - screen.dp(Zones.SIDE_MARGIN_DP), rect.right)
            } else {
                assertEquals(screen.clear.top + screen.dp(Zones.BAR_MARGIN_DP), rect.top)
                assertEquals(
                    screen.height - screen.clear.bottom - screen.dp(Zones.BAR_MARGIN_DP),
                    rect.bottom,
                )
            }
        }
    }

    @Test
    fun withButtonsTheBottomStripReachesOverTheNavigationBar() {
        val bottom = Zones.zoneRect(Edge.Bottom, TriggerConfig(edge = Edge.Bottom), screen)
        assertEquals(2436, bottom.bottom)
        assertEquals(2436 - 36, bottom.top)
    }

    @Test
    fun withGesturesOrOnRequestTheBottomStripStaysAboveTheBand() {
        val gestures = screen.copy(gestureNavigation = true)
        assertEquals(
            2436 - 126,
            Zones.zoneRect(Edge.Bottom, TriggerConfig(edge = Edge.Bottom), gestures).bottom,
        )

        val raised = Zones.zoneRect(
            Edge.Bottom,
            TriggerConfig(edge = Edge.Bottom, coverBar = false),
            screen,
        )
        assertEquals(2436 - 126, raised.bottom)
    }

    @Test
    fun theTopAndSideStripsStayAboveWhatTheyMustKeepClearOf() {
        val topBand = screen.copy(clear = Edges(top = 160))
        assertEquals(160, Zones.zoneRect(Edge.Top, TriggerConfig(edge = Edge.Top), topBand).top)
        val sideBar = screen.copy(clear = Edges(right = 126))
        assertEquals(
            1080 - 126,
            Zones.zoneRect(Edge.Right, TriggerConfig(edge = Edge.Right), sideBar).right,
        )
    }

    @Test
    fun theKeyboardShortensTheSideZonesButLeavesTheBottomOneAtTheEdge() {
        val withKeyboard = screen.copy(keyboardTop = 1400)
        val bottom = Zones.zoneRect(Edge.Bottom, TriggerConfig(edge = Edge.Bottom), withKeyboard)
        assertEquals(2436, bottom.bottom)
        assertEquals(screen.dp(12f), bottom.height)

        val aboveTheBar = Zones.zoneRect(
            Edge.Bottom,
            TriggerConfig(edge = Edge.Bottom, coverBar = false),
            withKeyboard,
        )
        assertEquals(2436 - 126, aboveTheBar.bottom)
        val left = Zones.zoneRect(Edge.Left, TriggerConfig(edge = Edge.Left), withKeyboard)
        assertEquals(1400 - screen.dp(Zones.BAR_MARGIN_DP), left.bottom)
    }

    @Test
    fun theThicknessSetsHowFarTheZoneReachesInwards() {
        val thin = Zones.zoneRect(Edge.Left, TriggerConfig(edge = Edge.Left, thickness = 4), screen)
        val thick = Zones.zoneRect(
            Edge.Left,
            TriggerConfig(edge = Edge.Left, thickness = 36),
            screen,
        )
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
}

class ClearEdgesTest {
    private val notch = Edges(top = 108)
    private val bands = Edges(top = 144, left = 78, right = 78, bottom = 120)
    private val mandatory = Edges(top = 144, bottom = 120)

    @Test
    fun withGestureNavigationTheTopAndTheBottomCountAndTheSidesDoNot() {
        val clear = clearEdges(notch, bands, mandatory, barOnSides = false)
        assertEquals(Edges(top = 144, left = 0, right = 0, bottom = 120), clear)
    }

    @Test
    fun withButtonsTheSidesCountTooSoASideNavigationBarIsKeptClear() {
        val sideBar = Edges(top = 144, right = 126, bottom = 120)
        val clear = clearEdges(notch, sideBar, mandatory, barOnSides = true)
        assertEquals(Edges(top = 144, left = 0, right = 126, bottom = 120), clear)
    }

    @Test
    fun theCutoutCountsEvenWhereNoGestureBandIs() {
        val wideCutout = Edges(top = 108, left = 36)
        val clear = clearEdges(wideCutout, Edges.NONE, Edges.NONE, barOnSides = false)
        assertEquals(Edges(top = 108, left = 36), clear)
    }

    @Test
    fun aFullScreenAppShowsAsNothingAtTheTop() {
        assertFalse(Edges(top = 144).isFullScreen())
        assertTrue(
            clearEdges(
                Edges.NONE,
                Edges(bottom = 36),
                Edges(bottom = 36),
                barOnSides = false,
            ).isFullScreen(),
        )
    }
}
