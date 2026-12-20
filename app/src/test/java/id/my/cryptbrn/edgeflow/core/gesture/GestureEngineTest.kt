package id.my.cryptbrn.edgeflow.core.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureEngineTest {
    private val holdMs = 150L
    private val slop = 8f

    private fun engine(
        hasHold: Boolean = true,
        instantPrimary: Boolean = false,
        instantSecondary: Boolean = false,
    ): GestureEngine {
        var select = GestureEngine.SELECT_DP
        if (instantPrimary) {
            select = GestureEngine.SELECT_INSTANT_DP
        }
        return GestureEngine(select, holdMs, slop, hasHold, instantPrimary, instantSecondary)
    }

    private fun selected(engine: GestureEngine) {
        engine.down(1000)
        engine.move(depthDp = 30f, alongDp = 0f, slotUnderFinger = 0, slotCenterDp = 20f, timeMs = 1010)
        assertEquals(GestureEngine.Phase.Pending, engine.phase)
        val events = engine.move(45f, 0f, 0, 20f, 1020)
        assertEquals(listOf(GestureEvent.Selected(0), GestureEvent.Progress(45f, 20f)), events)
    }

    @Test
    fun theFingerIsFollowedBeforeAnythingIsDecided() {
        val engine = engine()
        engine.down(1000)
        assertEquals(emptyList<GestureEvent>(), engine.move(5f, 0f, 0, 20f, 1010))
        assertEquals(listOf(GestureEvent.Progress(10f, 1f)), engine.move(10f, 1f, 0, 20f, 1020))
        assertEquals(GestureEngine.Phase.Pending, engine.phase)
    }

    @Test
    fun anInwardSwipeSelectsTheZoneUnderTheFingerAndRunsOnLift() {
        val engine = engine()
        engine.down(1000)
        engine.move(30f, 2f, 1, 30f, 1010)
        assertEquals(GestureEngine.Phase.Pending, engine.phase)
        val events = engine.move(45f, 2f, 1, 30f, 1020)
        assertEquals(listOf(GestureEvent.Selected(1), GestureEvent.Progress(45f, 30f)), events)
        assertEquals(GestureEngine.Phase.Inward, engine.phase)
        assertFalse(engine.held)
        assertEquals(listOf(GestureEvent.Release(1, held = false)), engine.up(1050))
        assertEquals(GestureEngine.Phase.Idle, engine.phase)
    }

    @Test
    fun slidingAlongTheEdgeRunsTheEdgeSwipeAtOnce() {
        val engine = engine()
        engine.down(1000)
        engine.move(5f, 30f, 0, 20f, 1010)
        assertEquals(listOf(GestureEvent.AlongSwipe(towardsEnd = true)), engine.move(5f, 45f, 0, 20f, 1020))
        assertEquals(GestureEngine.Phase.Done, engine.phase)
        assertEquals(emptyList<GestureEvent>(), engine.up(1100))

        engine.down(2000)
        assertEquals(listOf(GestureEvent.AlongSwipe(towardsEnd = false)), engine.move(5f, -45f, 0, 20f, 2010))
    }

    @Test
    fun aFingerThatMovesInwardsIsNeverAnEdgeSwipe() {
        val engine = engine()
        engine.down(1000)
        assertEquals(
            listOf(GestureEvent.Selected(0), GestureEvent.Progress(30f, 60f)),
            engine.move(30f, 60f, 0, 20f, 1010),
        )
        assertEquals(GestureEngine.Phase.Inward, engine.phase)
    }

    @Test
    fun goingBackToTheEdgeDeselects() {
        val engine = engine()
        selected(engine)
        assertEquals(listOf(GestureEvent.Deselected), engine.move(20f, 0f, 0, 20f, 1100))
        assertEquals(-1, engine.slot)
        assertEquals(listOf(GestureEvent.Cancelled), engine.up(1200))
    }

    @Test
    fun aLongSwipeThatPausesArmsTheHoldAction() {
        val engine = engine()
        selected(engine)
        assertEquals(listOf(GestureEvent.Progress(110f, 20f)), engine.move(110f, 0f, 0, 20f, 1100))
        assertEquals(listOf(GestureEvent.Progress(111f, 20f)), engine.move(111f, 0f, 0, 20f, 1150))
        assertFalse(engine.held)
        assertEquals(listOf(GestureEvent.Progress(111f, 20f), GestureEvent.Held), engine.move(111f, 0f, 0, 20f, 1260))
        assertTrue(engine.held)
        assertEquals(listOf(GestureEvent.Release(0, held = true)), engine.up(1300))
    }

    @Test
    fun theTimerArmsTheHoldWhileTheFingerStaysStill() {
        val engine = engine()
        selected(engine)
        engine.move(110f, 0f, 0, 20f, 1100)
        assertEquals(1100L + holdMs + 1, engine.holdCheckAt())
        assertEquals(emptyList<GestureEvent>(), engine.timer(1100L + holdMs))
        assertEquals(listOf(GestureEvent.Held), engine.timer(1100L + holdMs + 2))
        assertEquals(GestureEngine.NO_TIME, engine.holdCheckAt())
    }

    @Test
    fun comingBackBeforeTheHoldLeavesItUnarmed() {
        val engine = engine()
        selected(engine)
        engine.move(110f, 0f, 0, 20f, 1100)
        assertEquals(listOf(GestureEvent.Progress(60f, 20f)), engine.move(60f, 0f, 0, 20f, 1120))
        assertEquals(emptyList<GestureEvent>(), engine.timer(5000))
        assertEquals(listOf(GestureEvent.Release(0, held = false)), engine.up(5100))
    }

    @Test
    fun withoutAHoldActionNothingIsArmed() {
        val engine = engine(hasHold = false)
        selected(engine)
        engine.move(110f, 0f, 0, 20f, 1100)
        assertEquals(GestureEngine.NO_TIME, engine.holdCheckAt())
        assertEquals(emptyList<GestureEvent>(), engine.timer(5000))
        assertEquals(listOf(GestureEvent.Release(0, held = false)), engine.up(5100))
    }

    @Test
    fun anInstantQuickActionFiresWhenTheZoneIsSelected() {
        val engine = engine(instantPrimary = true)
        engine.down(1000)
        engine.move(30f, 0f, 0, 20f, 1010)
        assertEquals(listOf(GestureEvent.Selected(0), GestureEvent.PrimaryNow), engine.move(45f, 0f, 0, 20f, 1020))
        assertEquals(GestureEngine.Phase.Done, engine.phase)
        assertEquals(emptyList<GestureEvent>(), engine.up(1100))
    }

    @Test
    fun anInstantHoldActionFiresWhenItIsArmed() {
        val engine = engine(instantSecondary = true)
        selected(engine)
        engine.move(110f, 0f, 0, 20f, 1100)
        assertEquals(
            listOf(GestureEvent.Progress(111f, 20f), GestureEvent.Held, GestureEvent.SecondaryNow),
            engine.move(111f, 0f, 0, 20f, 1260),
        )
        assertEquals(GestureEngine.Phase.Done, engine.phase)
    }

    @Test
    fun aLiftWithoutTravelIsReleasedAsAPossiblePress() {
        val engine = engine()
        engine.down(1000)
        assertEquals(listOf(GestureEvent.Released(moved = false, heldMs = 80)), engine.up(1080))

        engine.down(2000)
        engine.move(4f, -3f, 0, 20f, 2010)
        assertEquals(listOf(GestureEvent.Released(moved = false, heldMs = 100)), engine.up(2100))

        engine.down(3000)
        engine.move(1f, 20f, 0, 20f, 3010)
        assertEquals(listOf(GestureEvent.Released(moved = true, heldMs = 100)), engine.up(3100))
    }

    @Test
    fun nearTheLandingPointTheFingerChoosesTheZoneAndTheShapeSnapsToIt() {
        val engine = engine()
        selected(engine)
        assertEquals(
            listOf(GestureEvent.Selected(1), GestureEvent.Progress(45f, 40f)),
            engine.move(45f, 20f, 1, 40f, 1100),
        )
        assertEquals(listOf(GestureEvent.Progress(45f, 70f)), engine.move(45f, 70f, 2, 80f, 1200))
    }

    @Test
    fun cancelForgetsTheGesture() {
        val engine = engine()
        selected(engine)
        assertEquals(listOf(GestureEvent.Cancelled), engine.cancel())
        assertEquals(emptyList<GestureEvent>(), engine.up(2000))
        assertFalse(engine.isTracking())
    }

    @Test
    fun aLiftWithoutAFingerEndsNothing() {
        val engine = engine()
        assertEquals(emptyList<GestureEvent>(), engine.up(1000))
        assertEquals(emptyList<GestureEvent>(), engine.cancel())
    }
}
