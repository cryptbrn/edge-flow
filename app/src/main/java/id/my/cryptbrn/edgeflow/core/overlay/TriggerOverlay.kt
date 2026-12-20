package id.my.cryptbrn.edgeflow.core.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.util.Log
import id.my.cryptbrn.edgeflow.core.gesture.GestureEngine
import id.my.cryptbrn.edgeflow.core.gesture.GestureEvent
import id.my.cryptbrn.edgeflow.core.gesture.ZoneRect
import id.my.cryptbrn.edgeflow.core.gesture.Zones
import id.my.cryptbrn.edgeflow.core.model.AppSettings
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig

internal class TriggerOverlay(context: Context) : View(context) {
    interface Host {
        fun isInteractive(): Boolean

        fun onGestureStart(trigger: TriggerOverlay, downX: Float, downY: Float)

        fun onGestureEvents(trigger: TriggerOverlay, events: List<GestureEvent>)

        fun onGestureEnd(trigger: TriggerOverlay)

        fun onReflectedTouch(trigger: TriggerOverlay)
    }

    var host: Host? = null
    lateinit var config: TriggerConfig
        internal set

    var zone: ZoneRect = ZoneRect(0, 0, 0, 0)
        internal set

    var holdDurationMs: Long = AppSettings.DEFAULT_HOLD_DURATION_MS.toLong()

    var passingThrough = false

    private val density = resources.displayMetrics.density
    private val slopDp = ViewConfiguration.get(context).scaledTouchSlop / density
    private val marker = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markerShape = RectF()
    private var engine: GestureEngine? = null
    private var pointerId = MotionEvent.INVALID_POINTER_ID
    private var downX = 0f
    private var downY = 0f
    private val holdTimer = Runnable {
        val current = engine
        if (current != null && current.isTracking()) {
            deliver(current.timer(SystemClock.uptimeMillis()))
        }
    }

    private class Place(
        val depthDp: Float,
        val alongDp: Float,
        val slot: Int,
        val slotCenterDp: Float,
    )

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        marker.color = MARKER_COLOR
    }

    fun isTracking(): Boolean {
        val current = engine
        if (current == null) {
            return false
        }
        return current.isTracking()
    }

    fun cancelGesture() {
        val current = engine
        engine = null
        removeCallbacks(holdTimer)
        if (current != null) {
            deliver(current.cancel())
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = listOf(Rect(0, 0, width, height))
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val opacity = Zones.alpha(config.opacity)
        if (opacity == 0 || width == 0 || height == 0) {
            return
        }
        marker.alpha = opacity
        val radius = MARKER_RADIUS_DP * density
        val inset = MARKER_INSET_DP * density
        if (config.edge.isHorizontal()) {
            markerShape.set(inset, height - inset - 2f * radius, width - inset, height - inset)
        } else {
            var x = width - inset - 2f * radius
            if (config.edge == Edge.Left) {
                x = inset
            }
            markerShape.set(x, inset, x + 2f * radius, height - inset)
        }
        canvas.drawRoundRect(markerShape, radius, radius, marker)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (passingThrough) {
            if (action == MotionEvent.ACTION_DOWN) {
                Log.d(TAG, "A replayed touch bounced back onto the strip")
                host?.onReflectedTouch(this)
            }
            return false
        }
        if (action == MotionEvent.ACTION_DOWN) {
            return onTouchDown(event)
        }
        val current = engine
        if (current == null || !current.isTracking()) {
            return false
        }
        if (action == MotionEvent.ACTION_MOVE) {
            onTouchMove(event, current)
            return true
        }
        if (action == MotionEvent.ACTION_POINTER_UP && event.getPointerId(event.actionIndex) != pointerId) {
            return true
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            onLift(event, current)
            return false
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            onCancel(current)
            return false
        }
        return true
    }

    private fun onTouchDown(event: MotionEvent): Boolean {
        val currentHost = host
        if (currentHost == null || !currentHost.isInteractive()) {
            engine = null
            return false
        }
        pointerId = event.getPointerId(0)
        downX = event.rawX
        downY = event.rawY
        val started = GestureEngine(
            selectDp = selectDp(),
            holdAfterMs = holdDurationMs,
            slopDp = slopDp,
            hasHoldAction = landedOnAHoldAction(event),
            instantPrimary = config.instantPrimary,
            instantSecondary = config.instantSecondary,
            snapToZones = config.segments.size > 1,
        )
        engine = started
        started.down(event.eventTime)
        currentHost.onGestureStart(this, downX, downY)
        return true
    }

    private fun selectDp(): Float {
        var selectDp = GestureEngine.SELECT_DP
        if (config.instantPrimary) {
            selectDp = GestureEngine.SELECT_INSTANT_DP
        }
        return selectDp
    }

    private fun landedOnAHoldAction(event: MotionEvent): Boolean {
        val zones = config.segments
        if (zones.isEmpty()) {
            return false
        }
        val landing = zones[placeOf(event.rawX, event.rawY).slot]
        return landing.hold.isSet()
    }

    private fun onTouchMove(event: MotionEvent, current: GestureEngine) {
        val place = placeOf(event.rawX, event.rawY)
        deliver(
            current.move(
                depthDp = place.depthDp,
                alongDp = place.alongDp,
                slotUnderFinger = place.slot,
                slotCenterDp = place.slotCenterDp,
                timeMs = event.eventTime,
            )
        )
        current.hasHoldAction = chosenZoneHasAHoldAction(current.slot)
        armHoldTimer(current)
        finishIfOver()
    }

    private fun onLift(event: MotionEvent, current: GestureEngine) {
        val place = placeOf(event.rawX, event.rawY)
        val events = current.lift(
            depthDp = place.depthDp,
            alongDp = place.alongDp,
            slotUnderFinger = place.slot,
            slotCenterDp = place.slotCenterDp,
            timeMs = event.eventTime,
        )
        finish(events)
    }

    private fun onCancel(current: GestureEngine) {
        finish(current.cancel())
    }

    private fun finish(events: List<GestureEvent>) {
        engine = null
        removeCallbacks(holdTimer)
        deliver(events)
        host?.onGestureEnd(this)
    }

    private fun chosenZoneHasAHoldAction(slot: Int): Boolean {
        val zones = config.segments
        if (slot < 0 || slot >= zones.size) {
            return false
        }
        return zones[slot].hold.isSet()
    }

    private fun placeOf(x: Float, y: Float): Place {
        var depthPx = 0f
        var alongPx = x - downX
        val edge = config.edge
        if (edge == Edge.Bottom) {
            depthPx = downY - y
        }
        if (edge == Edge.Top) {
            depthPx = y - downY
        }
        if (edge == Edge.Left) {
            depthPx = x - downX
            alongPx = y - downY
        }
        if (edge == Edge.Right) {
            depthPx = downX - x
            alongPx = y - downY
        }
        val slot = zoneOf(x, y)
        var centerPx = zone.top + zoneMiddle(slot) - downY
        if (config.edge.isHorizontal()) {
            centerPx = zone.left + zoneMiddle(slot) - downX
        }
        return Place(
            depthDp = depthPx / density,
            alongDp = alongPx / density,
            slot = slot,
            slotCenterDp = centerPx / density,
        )
    }

    private fun zoneOf(x: Float, y: Float): Int {
        var slot = 0
        if (config.edge.isHorizontal()) {
            slot = config.segmentAt(x - zone.left, zone.width)
        } else {
            slot = config.segmentAt(y - zone.top, zone.height)
        }
        return slot
    }

    private fun zoneMiddle(slot: Int): Float {
        val count = config.segments.size.coerceAtLeast(1)
        var length = zone.width.toFloat()
        if (!config.edge.isHorizontal()) {
            length = zone.height.toFloat()
        }
        return slot * length / count + length / (2 * count)
    }

    private fun armHoldTimer(current: GestureEngine) {
        val at = current.holdCheckAt()
        removeCallbacks(holdTimer)
        if (at == GestureEngine.NO_TIME) {
            return
        }
        var delay = at - SystemClock.uptimeMillis()
        if (delay < 0L) {
            delay = 0L
        }
        postDelayed(holdTimer, delay)
    }

    private fun finishIfOver() {
        val current = engine
        if (current != null && !current.isTracking()) {
            host?.onGestureEnd(this)
        }
    }

    private fun deliver(events: List<GestureEvent>) {
        val currentHost = host
        if (currentHost == null || events.isEmpty()) {
            return
        }
        currentHost.onGestureEvents(this, events)
    }

    companion object {
        private const val TAG = "EdgeFlow"

        const val MARKER_COLOR: Int = 0xFFFFFFFF.toInt()
        const val MARKER_RADIUS_DP = 1.25f
        const val MARKER_INSET_DP = 3f
    }
}
