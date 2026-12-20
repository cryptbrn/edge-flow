package id.my.cryptbrn.edgeflow.core.config

import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.Segment
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentCodecTest {
    private val zones = listOf(
        Segment(ActionSpec(Action.Back), ActionSpec(Action.PreviousApp)),
        Segment(ActionSpec(Action.OpenApp, "id.bank.app")),
        Segment(ActionSpec(Action.Home), ActionSpec(Action.Recents)),
    )

    @Test
    fun zonesSurviveATripThroughTheString() {
        val text = SegmentCodec.encode(zones)
        assertEquals("Back,|PreviousApp,;OpenApp,id.bank.app|None,;Home,|Recents,", text)
        assertEquals(zones, SegmentCodec.decode(text, emptyList()))
    }

    @Test
    fun nothingStoredGivesTheDefaults() {
        assertEquals(zones, SegmentCodec.decode(null, zones))
        assertEquals(zones, SegmentCodec.decode("", zones))
        assertEquals(zones, SegmentCodec.decode(";;", zones))
    }

    @Test
    fun anUnknownActionIsNoAction() {
        val decoded = SegmentCodec.decode("Teleport,|", emptyList())
        assertEquals(Action.None, decoded[0].quick.action)
        assertEquals(Action.None, decoded[0].hold.action)
    }

    @Test
    fun thereAreNeverMoreThanFourZones() {
        val many = SegmentCodec.encode(List(7) { Segment() })
        assertEquals(TriggerConfig.MAX_SEGMENTS, SegmentCodec.decode(many, emptyList()).size)
    }

    @Test
    fun defaultsHaveActionsOnEveryEdge() {
        for (edge in Edge.entries) {
            assertTrue("$edge", Defaults.trigger(edge).hasAction())
        }
    }
}
