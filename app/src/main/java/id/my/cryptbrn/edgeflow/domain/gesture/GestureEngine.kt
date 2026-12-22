package id.my.cryptbrn.edgeflow.domain.gesture

import kotlin.math.abs
import kotlin.math.max

internal sealed class GestureEvent {
    data class Progress(val depthDp: Float, val alongDp: Float) : GestureEvent()

    data class Selected(val slot: Int) : GestureEvent()

    data object Deselected : GestureEvent()

    data object Held : GestureEvent()

    data object Unheld : GestureEvent()

    data object PrimaryNow : GestureEvent()

    data object SecondaryNow : GestureEvent()

    data class Release(val slot: Int, val held: Boolean) : GestureEvent()

    data class AlongSwipe(val towardsEnd: Boolean) : GestureEvent()

    data object Cancelled : GestureEvent()

    data class Released(val moved: Boolean, val heldMs: Long) : GestureEvent()
}

internal class GestureEngine(
    private val selectDp: Float,
    private val holdAfterMs: Long,
    private val slopDp: Float,
    hasHoldAction: Boolean,
    private val instantPrimary: Boolean,
    private val instantSecondary: Boolean,
    private val snapToZones: Boolean,
) {
    var hasHoldAction = hasHoldAction

    enum class Phase {
        Idle,
        Pending,
        Inward,
        Done,
    }

    var phase: Phase = Phase.Idle
        private set

    var slot = -1
        private set

    var held = false
        private set

    private var downTimeMs = 0L
    private var holdStartMs = NO_TIME
    private var backSinceMs = NO_TIME
    private var moved = false
    private var lastDepthDp = 0f
    private var lastAlongDp = 0f

    fun isTracking(): Boolean {
        return phase != Phase.Idle
    }

    fun checkAt(): Long {
        if (phase != Phase.Inward || slot < 0) {
            return NO_TIME
        }
        var next = NO_TIME
        if (!held && holdStartMs != NO_TIME) {
            next = holdStartMs + holdAfterMs + 1
        }
        if (backSinceMs != NO_TIME) {
            val offAt = backSinceMs + BACK_CANCEL_MS + 1
            if (next == NO_TIME || offAt < next) {
                next = offAt
            }
        }
        return next
    }

    fun down(timeMs: Long) {
        phase = Phase.Pending
        downTimeMs = timeMs
        holdStartMs = NO_TIME
        backSinceMs = NO_TIME
        moved = false
        held = false
        slot = -1
        lastDepthDp = 0f
        lastAlongDp = 0f
    }

    fun move(depthDp: Float, alongDp: Float, slotUnderFinger: Int, slotCenterDp: Float, timeMs: Long): List<GestureEvent> {
        lastDepthDp = depthDp
        lastAlongDp = alongDp
        val out = ArrayList<GestureEvent>(2)
        if (abs(depthDp) > slopDp || abs(alongDp) > slopDp) {
            moved = true
        }

        if (phase == Phase.Pending) {
            val travel = max(abs(depthDp), abs(alongDp))
            if (travel <= START_DP) {
                if (travel > SHOW_DP) {
                    out.add(GestureEvent.Progress(depthDp, alongDp))
                }
                return out
            }
            if (abs(depthDp) <= DIRECTION_DP) {
                phase = Phase.Done
                out.add(GestureEvent.AlongSwipe(alongDp > 0f))
                return out
            }
            phase = Phase.Inward
        }
        if (phase != Phase.Inward) {
            return out
        }

        val along = abs(alongDp) < ALONG_TOLERANCE_DP
        var shownAlong = alongDp
        if (along && snapToZones) {
            shownAlong = slotCenterDp
        }
        if (depthDp <= selectDp) {
            if (slot < 0) {
                return out
            }
            if (backSinceMs == NO_TIME) {
                backSinceMs = timeMs
            }
            if (timeMs - backSinceMs > BACK_CANCEL_MS) {
                out.add(forget())
                return out
            }
            out.add(GestureEvent.Progress(depthDp, shownAlong))
            holdUpdate(timeMs, out)
            return out
        }
        backSinceMs = NO_TIME

        val wanted: Int
        if (along || slot < 0) {
            wanted = slotUnderFinger
        } else {
            wanted = slot
        }
        if (wanted != slot) {
            slot = wanted
            held = false
            holdStartMs = NO_TIME
            out.add(GestureEvent.Selected(slot))
            if (instantPrimary) {
                phase = Phase.Done
                out.add(GestureEvent.PrimaryNow)
                return out
            }
        }
        out.add(GestureEvent.Progress(depthDp, shownAlong))
        holdUpdate(timeMs, out)
        return out
    }

    private fun forget(): GestureEvent {
        slot = -1
        held = false
        holdStartMs = NO_TIME
        backSinceMs = NO_TIME
        return GestureEvent.Deselected
    }

    private fun holdUpdate(timeMs: Long, out: MutableList<GestureEvent>) {
        if (!hasHoldAction) {
            return
        }
        if (lastDepthDp > HOLD_DIST_DP) {
            if (holdStartMs == NO_TIME) {
                holdStartMs = timeMs
                return
            }
            if (!held && timeMs - holdStartMs > holdAfterMs) {
                held = true
                out.add(GestureEvent.Held)
                if (instantSecondary) {
                    phase = Phase.Done
                    out.add(GestureEvent.SecondaryNow)
                }
            }
            return
        }
        holdStartMs = NO_TIME
        if (held) {
            held = false
            out.add(GestureEvent.Unheld)
        }
    }

    fun check(timeMs: Long): List<GestureEvent> {
        val out = ArrayList<GestureEvent>(1)
        if (phase != Phase.Inward || slot < 0) {
            return out
        }
        if (backSinceMs != NO_TIME) {
            if (timeMs - backSinceMs > BACK_CANCEL_MS) {
                out.add(forget())
            }
            return out
        }
        if (!held) {
            holdUpdate(timeMs, out)
        }
        return out
    }

    fun lift(depthDp: Float, alongDp: Float, slotUnderFinger: Int, slotCenterDp: Float, timeMs: Long): List<GestureEvent> {
        val out = ArrayList<GestureEvent>(3)
        if (depthDp != lastDepthDp || alongDp != lastAlongDp) {
            out.addAll(move(depthDp, alongDp, slotUnderFinger, slotCenterDp, timeMs))
        }
        out.addAll(up(timeMs))
        return out
    }

    private fun up(timeMs: Long): List<GestureEvent> {
        val was = phase
        if (was == Phase.Idle) {
            return emptyList()
        }
        phase = Phase.Idle
        val out = ArrayList<GestureEvent>(1)
        if (was == Phase.Pending) {
            out.add(GestureEvent.Released(moved, timeMs - downTimeMs))
            return out
        }
        if (was == Phase.Inward) {
            if (slot >= 0) {
                out.add(GestureEvent.Release(slot, held))
            } else {
                out.add(GestureEvent.Cancelled)
            }
        }
        return out
    }

    fun cancel(): List<GestureEvent> {
        val was = phase
        phase = Phase.Idle
        if (was == Phase.Idle) {
            return emptyList()
        }
        return listOf(GestureEvent.Cancelled)
    }

    companion object {
        const val SHOW_DP = 8f

        const val START_DP = 40f

        const val DIRECTION_DP = 14f

        const val SELECT_DP = 24f
        const val SELECT_INSTANT_DP = 16f

        const val ALONG_TOLERANCE_DP = 56f

        const val HOLD_DIST_DP = 102f

        const val BACK_CANCEL_MS = 300L

        const val NO_TIME = -1L
    }
}
