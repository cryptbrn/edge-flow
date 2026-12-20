package id.my.cryptbrn.edgeflow.core

import android.graphics.drawable.Drawable
import kotlin.math.max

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
    private val density: Float
        get() {
            return feedback.resources.displayMetrics.density
        }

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
        val segments = config.segments
        if (event is GestureEvent.Progress) {
            show()
            feedback.moveTo(max(0f, event.depthDp) * density, event.alongDp * density)
        }
        if (event is GestureEvent.Selected) {
            slot = event.slot
            show()
            val segment = segments.getOrNull(slot)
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
            run(segments.getOrNull(slot)?.quick)
        }
        if (event == GestureEvent.SecondaryNow) {
            run(segments.getOrNull(slot)?.hold)
        }
        if (event is GestureEvent.Release) {
            slot = event.slot
            val segment = segments.getOrNull(slot)
            var spec = segment?.quick
            if (event.held) {
                spec = segment?.hold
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

    private fun run(spec: ActionSpec?) {
        if (spec == null || !spec.isSet()) {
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
