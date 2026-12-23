package id.my.cryptbrn.edgeflow.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TriggerTest {
    private val home = ActionSpec(Action.Home)
    private val recents = ActionSpec(Action.Recents)
    private val zones = listOf(
        Segment(home),
        Segment(ActionSpec(Action.Back), ActionSpec(Action.PreviousApp)),
    )

    @Test
    fun aTouchLandsInTheRightZone() {
        val trigger =
            TriggerConfig(edge = Edge.Bottom, segments = listOf(Segment(), Segment(), Segment()))
        assertEquals(0, trigger.segmentAt(offset = 0f, zoneLength = 300))
        assertEquals(0, trigger.segmentAt(offset = 99f, zoneLength = 300))
        assertEquals(1, trigger.segmentAt(offset = 100f, zoneLength = 300))
        assertEquals(2, trigger.segmentAt(offset = 299f, zoneLength = 300))
        assertEquals(2, trigger.segmentAt(offset = 500f, zoneLength = 300))
    }

    @Test
    fun changingTheZoneCountKeepsWhatIsAlreadySet() {
        val trigger = TriggerConfig(edge = Edge.Left, segments = zones)
        val grown = trigger.withZoneCount(4)
        assertEquals(4, grown.segments.size)
        assertEquals(zones[0], grown.segments[0])
        assertEquals(zones[1], grown.segments[1])
        assertEquals(Segment(), grown.segments[2])

        val shrunk = trigger.withZoneCount(1)
        assertEquals(1, shrunk.segments.size)
        assertEquals(zones[0], shrunk.segments[0])
    }

    @Test
    fun theZoneCountStaysBetweenOneAndFour() {
        val trigger = TriggerConfig(edge = Edge.Top, segments = zones)
        assertEquals(1, trigger.withZoneCount(0).segments.size)
        assertEquals(TriggerConfig.MAX_SEGMENTS, trigger.withZoneCount(9).segments.size)
    }

    @Test
    fun anActionCanBePutInEachOfTheFourSlots() {
        val trigger = TriggerConfig(edge = Edge.Right, segments = zones)
        val changed = trigger
            .withAction(1, Slot.Quick, recents)
            .withAction(0, Slot.Hold, recents)
            .withAction(0, Slot.SwipeStart, home)
            .withAction(0, Slot.SwipeEnd, recents)
        assertEquals(recents, changed.segments[1].quick)
        assertEquals(ActionSpec(Action.PreviousApp), changed.segments[1].hold)
        assertEquals(home, changed.segments[0].quick)
        assertEquals(recents, changed.segments[0].hold)
        assertEquals(home, changed.swipeStart)
        assertEquals(recents, changed.swipeEnd)
    }

    @Test
    fun aZoneThatDoesNotExistIsLeftAlone() {
        val trigger = TriggerConfig(edge = Edge.Bottom, segments = zones)
        assertSame(trigger, trigger.withAction(7, Slot.Quick, recents))
        assertSame(trigger, trigger.withAction(-1, Slot.Hold, recents))
    }

    @Test
    fun aZoneWithoutADepthOfItsOwnTakesTheDefaultOfItsEdge() {
        assertEquals(24, TriggerConfig(edge = Edge.Left).depth)
        assertEquals(24, TriggerConfig(edge = Edge.Right).depth)
        assertEquals(12, TriggerConfig(edge = Edge.Bottom).depth)
        assertEquals(12, TriggerConfig(edge = Edge.Top).depth)
        assertEquals(30, TriggerConfig(edge = Edge.Left, thickness = 30).depth)
    }

    @Test
    fun aTriggerWithNothingAssignedDoesNothing() {
        assertFalse(TriggerConfig(edge = Edge.Top).hasAction())
        assertFalse(
            TriggerConfig(edge = Edge.Top, swipeStart = ActionSpec(Action.None)).hasAction(),
        )

        assertTrue(TriggerConfig(edge = Edge.Top, swipeEnd = recents).hasAction())
        assertTrue(
            TriggerConfig(edge = Edge.Top, segments = listOf(Segment(hold = recents))).hasAction(),
        )
    }
}
