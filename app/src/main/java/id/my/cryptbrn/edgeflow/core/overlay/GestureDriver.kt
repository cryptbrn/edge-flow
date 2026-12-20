package id.my.cryptbrn.edgeflow.core.overlay

import android.graphics.drawable.Drawable
import kotlin.math.max
import id.my.cryptbrn.edgeflow.core.config.Defaults
import id.my.cryptbrn.edgeflow.core.gesture.GestureEvent
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig

internal class GestureDriver(
    private val feedback: FeedbackView,
    private val animationOn: () -> Boolean,
    private val iconFor: (ActionSpec?) -> Drawable?,
    private val onTick: () -> Unit,
    private val onAction: (ActionSpec) -> Unit,
    private val onUnusedTouch: (x: Float, y: Float, heldMs: Long) -> Unit,
) {
    private var config: TriggerConfig = Defaults.trigger(Edge.Bottom)
    private var downX = 0f
    private var downY = 0f
    private var anchorX = 0f
    private var anchorY = 0f
    private var slot = 0
    private var active = false

    fun begin(config: TriggerConfig, x: Float, y: Float, anchorX: Float, anchorY: Float) {
        this.config = config
        downX = x
        downY = y
        this.anchorX = anchorX
        this.anchorY = anchorY
        slot = 0
        active = false
    }

    fun handle(event: GestureEvent) {
        if (event is GestureEvent.Progress) {
            show()
            feedback.moveTo(depthPx(event.depthDp), alongPx(event.alongDp))
        }
        if (event is GestureEvent.Selected) {
            slot = event.slot
            show()
            val segment = config.segments.getOrNull(slot)
            feedback.setIcons(iconFor(segment?.quick), iconFor(segment?.hold))
            feedback.setHolding(false)
            onTick()
        }
        if (event == GestureEvent.Held) {
            feedback.setHolding(true)
            onTick()
        }
        if (event == GestureEvent.Unheld) {
            feedback.setHolding(false)
        }
        if (event == GestureEvent.PrimaryNow) {
            run(quickOf(slot))
        }
        if (event == GestureEvent.SecondaryNow) {
            run(holdOf(slot))
        }
        if (event is GestureEvent.Release) {
            slot = event.slot
            var spec = quickOf(slot)
            if (event.held) {
                spec = holdOf(slot)
            }
            run(spec)
        }
        if (event is GestureEvent.AlongSwipe) {
            var spec = config.swipeStart
            if (event.towardsEnd) {
                spec = config.swipeEnd
            }
            hide(fired = false)
            run(spec)
        }
        if (event == GestureEvent.Deselected || event == GestureEvent.Cancelled) {
            hide(fired = false)
        }
        if (event is GestureEvent.Released) {
            hide(fired = false)
            if (!event.moved) {
                onUnusedTouch(downX, downY, event.heldMs)
            }
        }
    }

    fun abort() {
        feedback.hide()
        active = false
    }

    private fun quickOf(zone: Int): ActionSpec? {
        val segment = config.segments.getOrNull(zone)
        if (segment == null) {
            return null
        }
        return segment.quick
    }

    private fun holdOf(zone: Int): ActionSpec? {
        val segment = config.segments.getOrNull(zone)
        if (segment == null) {
            return null
        }
        return segment.hold
    }

    private fun depthPx(depthDp: Float): Float {
        val density = feedback.resources.displayMetrics.density
        return max(0f, depthDp) * density
    }

    private fun alongPx(alongDp: Float): Float {
        return alongDp * feedback.resources.displayMetrics.density
    }

    private fun run(spec: ActionSpec?) {
        if (spec == null) {
            hide(fired = false)
            return
        }
        if (!spec.isSet()) {
            hide(fired = false)
            return
        }
        hide(fired = true)
        onAction(spec)
    }

    private fun show() {
        if (active || !animationOn()) {
            return
        }
        active = true
        feedback.begin(config.edge, anchorX, anchorY, null, null)
    }

    private fun hide(fired: Boolean) {
        if (!active) {
            return
        }
        active = false
        if (fired) {
            feedback.fire()
        } else {
            feedback.cancel()
        }
    }
}
