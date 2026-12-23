package id.my.cryptbrn.edgeflow.domain.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureEngineTest {
    private val holdMs = 150L
    private val slop = 8f
    private val slot = 1
    private val slotCenter = 30f

    private var depth = 0f
    private var along = 0f

    private fun engine(
        hasHold: Boolean = true,
        instantPrimary: Boolean = false,
        instantSecondary: Boolean = false,
        snapToZones: Boolean = true,
    ): GestureEngine {
        var select = GestureEngine.SELECT_DP
        if (instantPrimary) {
            select = GestureEngine.SELECT_INSTANT_DP
        }
        return GestureEngine(
            select,
            holdMs,
            slop,
            hasHold,
            instantPrimary,
            instantSecondary,
            snapToZones,
        )
    }

    private fun move(
        engine: GestureEngine,
        depthDp: Float,
        alongDp: Float,
        timeMs: Long,
    ): List<GestureEvent> {
        depth = depthDp
        along = alongDp
        return engine.move(depthDp, alongDp, slot, slotCenter, timeMs)
    }

    private fun lift(engine: GestureEngine, timeMs: Long): List<GestureEvent> {
        return engine.lift(depth, along, slot, slotCenter, timeMs)
    }

    private fun selected(engine: GestureEngine): List<GestureEvent> {
        engine.down(1000)
        move(engine, 30f, 0f, 1010)
        assertEquals(GestureEngine.Phase.Pending, engine.phase)
        val events = move(engine, 45f, 0f, 1020)
        assertEquals(
            listOf(GestureEvent.Selected(slot), GestureEvent.Progress(45f, slotCenter)),
            events,
        )
        return events
    }

    @Test
    fun theFingerIsFollowedBeforeAnythingIsDecided() {
        val engine = engine()
        engine.down(1000)
        assertEquals(emptyList<GestureEvent>(), move(engine, 5f, 0f, 1010))
        assertEquals(listOf(GestureEvent.Progress(10f, 1f)), move(engine, 10f, 1f, 1020))
        assertEquals(GestureEngine.Phase.Pending, engine.phase)
    }

    @Test
    fun anInwardSwipeSelectsTheZoneUnderTheFingerAndRunsOnLift() {
        val engine = engine()
        engine.down(1000)
        move(engine, 30f, 2f, 1010)
        assertEquals(GestureEngine.Phase.Pending, engine.phase)
        assertEquals(
            listOf(GestureEvent.Selected(slot), GestureEvent.Progress(45f, slotCenter)),
            move(engine, 45f, 2f, 1020),
        )
        assertEquals(GestureEngine.Phase.Inward, engine.phase)
        assertFalse(engine.held)
        assertEquals(listOf(GestureEvent.Release(slot, held = false)), lift(engine, 1050))
        assertEquals(GestureEngine.Phase.Idle, engine.phase)
    }

    @Test
    fun aFlickIsJudgedByWhereTheFingerEnds() {
        val engine = engine()
        engine.down(1000)

        move(engine, 20f, 0f, 1010)
        assertEquals(
            listOf(
                GestureEvent.Selected(slot),
                GestureEvent.Progress(70f, slotCenter),
                GestureEvent.Release(slot, held = false),
            ),
            engine.lift(70f, 0f, slot, slotCenter, 1030),
        )
    }

    @Test
    fun withOneZoneTheShapeStaysUnderTheFinger() {
        val engine = engine(snapToZones = false)
        engine.down(1000)
        move(engine, 30f, 4f, 1010)
        assertEquals(
            listOf(GestureEvent.Selected(slot), GestureEvent.Progress(45f, 4f)),
            move(engine, 45f, 4f, 1020),
        )
    }

    @Test
    fun slidingAlongTheEdgeRunsTheEdgeSwipeAtOnce() {
        val engine = engine()
        engine.down(1000)
        move(engine, 5f, 30f, 1010)
        assertEquals(
            listOf(GestureEvent.AlongSwipe(towardsEnd = true)),
            move(engine, 5f, 45f, 1020),
        )
        assertEquals(GestureEngine.Phase.Done, engine.phase)
        assertEquals(emptyList<GestureEvent>(), lift(engine, 1100))

        engine.down(2000)
        assertEquals(
            listOf(GestureEvent.AlongSwipe(towardsEnd = false)),
            move(engine, 5f, -45f, 2010),
        )
    }

    @Test
    fun aFingerThatMovesInwardsIsNeverAnEdgeSwipe() {
        val engine = engine()
        engine.down(1000)

        assertEquals(
            listOf(GestureEvent.Selected(slot), GestureEvent.Progress(30f, 60f)),
            move(engine, 30f, 60f, 1010),
        )
        assertEquals(GestureEngine.Phase.Inward, engine.phase)
    }

    @Test
    fun aFingerThatSpringsBackAndLiftsAtOnceStillRunsTheAction() {
        val engine = engine()
        selected(engine)
        move(engine, 80f, 0f, 1100)
        assertEquals(listOf(GestureEvent.Progress(20f, slotCenter)), move(engine, 20f, 0f, 1200))
        assertEquals(slot, engine.slot)
        assertEquals(listOf(GestureEvent.Release(slot, held = false)), lift(engine, 1250))
    }

    @Test
    fun restingAtTheEdgeCallsTheSwipeOff() {
        val engine = engine()
        selected(engine)
        move(engine, 80f, 0f, 1100)
        assertEquals(listOf(GestureEvent.Progress(5f, slotCenter)), move(engine, 5f, 0f, 1200))
        assertEquals(1200L + GestureEngine.BACK_CANCEL_MS + 1, engine.checkAt())
        assertEquals(emptyList<GestureEvent>(), engine.check(1200L + GestureEngine.BACK_CANCEL_MS))
        assertEquals(
            listOf(GestureEvent.Deselected),
            engine.check(1201L + GestureEngine.BACK_CANCEL_MS),
        )
        assertEquals(-1, engine.slot)
        assertEquals(GestureEngine.NO_TIME, engine.checkAt())
        assertEquals(listOf(GestureEvent.Cancelled), lift(engine, 2000))
    }

    @Test
    fun goingInAgainAfterSpringingBackKeepsTheSwipe() {
        val engine = engine()
        selected(engine)
        move(engine, 80f, 0f, 1100)
        move(engine, 5f, 0f, 1200)
        move(engine, 60f, 0f, 1250)
        assertEquals(emptyList<GestureEvent>(), engine.check(1600))
        assertEquals(GestureEngine.NO_TIME, engine.checkAt())
        assertEquals(listOf(GestureEvent.Release(slot, held = false)), lift(engine, 1700))
    }

    @Test
    fun comingBackToTheEdgeCallsTheHoldOffButNotTheSwipe() {
        val engine = engine()
        selected(engine)
        move(engine, 110f, 0f, 1100)
        move(engine, 111f, 0f, 1260)
        assertTrue(engine.held)
        assertEquals(
            listOf(GestureEvent.Progress(10f, slotCenter), GestureEvent.Unheld),
            move(engine, 10f, 0f, 1300),
        )
        assertFalse(engine.held)
        assertEquals(listOf(GestureEvent.Release(slot, held = false)), lift(engine, 1330))
    }

    @Test
    fun aLongSwipeThatPausesArmsTheHoldAction() {
        val engine = engine()
        selected(engine)
        assertEquals(listOf(GestureEvent.Progress(110f, slotCenter)), move(engine, 110f, 0f, 1100))
        assertEquals(listOf(GestureEvent.Progress(111f, slotCenter)), move(engine, 111f, 0f, 1150))
        assertFalse(engine.held)
        assertEquals(
            listOf(GestureEvent.Progress(111f, slotCenter), GestureEvent.Held),
            move(engine, 111f, 0f, 1260),
        )
        assertTrue(engine.held)
        assertEquals(listOf(GestureEvent.Release(slot, held = true)), lift(engine, 1300))
    }

    @Test
    fun theTimerArmsTheHoldWhileTheFingerStaysStill() {
        val engine = engine()
        selected(engine)
        move(engine, 110f, 0f, 1100)
        assertEquals(1100L + holdMs + 1, engine.checkAt())
        assertEquals(emptyList<GestureEvent>(), engine.check(1100L + holdMs))
        assertEquals(listOf(GestureEvent.Held), engine.check(1100L + holdMs + 2))
        assertEquals(GestureEngine.NO_TIME, engine.checkAt())
    }

    @Test
    fun comingBackBeforeTheHoldLeavesItUnarmed() {
        val engine = engine()
        selected(engine)
        move(engine, 110f, 0f, 1100)
        assertEquals(listOf(GestureEvent.Progress(60f, slotCenter)), move(engine, 60f, 0f, 1120))
        assertEquals(emptyList<GestureEvent>(), engine.check(5000))
        assertEquals(listOf(GestureEvent.Release(slot, held = false)), lift(engine, 5100))
    }

    @Test
    fun withoutAHoldActionNothingIsArmed() {
        val engine = engine(hasHold = false)
        selected(engine)
        move(engine, 110f, 0f, 1100)
        assertEquals(GestureEngine.NO_TIME, engine.checkAt())
        assertEquals(emptyList<GestureEvent>(), engine.check(5000))
        assertEquals(listOf(GestureEvent.Release(slot, held = false)), lift(engine, 5100))
    }

    @Test
    fun anInstantQuickActionFiresWhenTheZoneIsSelected() {
        val engine = engine(instantPrimary = true)
        engine.down(1000)
        move(engine, 30f, 0f, 1010)
        assertEquals(
            listOf(GestureEvent.Selected(slot), GestureEvent.PrimaryNow),
            move(engine, 45f, 0f, 1020),
        )
        assertEquals(GestureEngine.Phase.Done, engine.phase)
        assertEquals(emptyList<GestureEvent>(), lift(engine, 1100))
    }

    @Test
    fun anInstantHoldActionFiresWhenItIsArmed() {
        val engine = engine(instantSecondary = true)
        selected(engine)
        move(engine, 110f, 0f, 1100)
        assertEquals(
            listOf(
                GestureEvent.Progress(111f, slotCenter),
                GestureEvent.Held,
                GestureEvent.SecondaryNow,
            ),
            move(engine, 111f, 0f, 1260),
        )
        assertEquals(GestureEngine.Phase.Done, engine.phase)
    }

    @Test
    fun aLiftWithoutTravelIsReleasedAsAPossiblePress() {
        val engine = engine()
        engine.down(1000)
        assertEquals(listOf(GestureEvent.Released(moved = false, heldMs = 80)), lift(engine, 1080))

        engine.down(2000)
        move(engine, 4f, -3f, 2010)
        assertEquals(listOf(GestureEvent.Released(moved = false, heldMs = 100)), lift(engine, 2100))

        engine.down(3000)
        move(engine, 1f, 20f, 3010)
        assertEquals(listOf(GestureEvent.Released(moved = true, heldMs = 100)), lift(engine, 3100))
    }

    @Test
    fun nearTheLandingPointTheFingerChoosesTheZone() {
        val engine = engine()
        selected(engine)
        assertEquals(
            listOf(GestureEvent.Selected(2), GestureEvent.Progress(45f, 40f)),
            engine.move(45f, 20f, 2, 40f, 1100),
        )

        assertEquals(listOf(GestureEvent.Progress(45f, 70f)), engine.move(45f, 70f, 3, 80f, 1200))
        assertEquals(
            listOf(GestureEvent.Release(2, held = false)),
            engine.lift(45f, 70f, 3, 80f, 1300),
        )
    }

    @Test
    fun cancelForgetsTheGesture() {
        val engine = engine()
        selected(engine)
        assertEquals(listOf(GestureEvent.Cancelled), engine.cancel())
        assertEquals(emptyList<GestureEvent>(), lift(engine, 2000))
        assertFalse(engine.isTracking())
    }

    @Test
    fun aLiftWithoutAFingerEndsNothing() {
        val engine = engine()
        assertEquals(emptyList<GestureEvent>(), lift(engine, 1000))
        assertEquals(emptyList<GestureEvent>(), engine.cancel())
    }
}
