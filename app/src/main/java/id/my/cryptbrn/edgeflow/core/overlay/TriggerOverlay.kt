package id.my.cryptbrn.edgeflow.core.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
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
        if (passingThrough) {
            return false
        }
        val action = event.actionMasked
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
            finish(current.up(event.eventTime))
            return false
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            finish(current.cancel())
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
        var selectDp = GestureEngine.SELECT_DP
        if (config.instantPrimary) {
            selectDp = GestureEngine.SELECT_INSTANT_DP
        }
        var hasHold = false
        val zones = config.segments
        if (zones.isNotEmpty()) {
            val landing = zones[zoneOf(event.rawX, event.rawY)]
            hasHold = landing.hold.isSet()
        }
        val started = GestureEngine(
            selectDp,
            holdDurationMs,
            slopDp,
            hasHold,
            config.instantPrimary,
            config.instantSecondary,
        )
        engine = started
        started.down(event.eventTime)
        currentHost.onGestureStart(this, downX, downY)
        return true
    }

    private fun onTouchMove(event: MotionEvent, current: GestureEngine) {
        val x = event.rawX
        val y = event.rawY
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
        var centerPx = 0f
        if (edge.isHorizontal()) {
            centerPx = zone.left + slotCenter(zone.width, slot) - downX
        } else {
            centerPx = zone.top + slotCenter(zone.height, slot) - downY
        }
        deliver(
            current.move(
                depthDp = depthPx / density,
                alongDp = alongPx / density,
                slotUnderFinger = slot,
                slotCenterDp = centerPx / density,
                timeMs = event.eventTime,
            )
        )
        val chosen = current.slot
        val zones = config.segments
        current.hasHoldAction = chosen >= 0 && chosen < zones.size && zones[chosen].hold.isSet()
        armHoldTimer(current)
        finishIfOver()
    }

    private fun finish(events: List<GestureEvent>) {
        engine = null
        removeCallbacks(holdTimer)
        deliver(events)
        host?.onGestureEnd(this)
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

    private fun slotCenter(zoneLength: Int, slot: Int): Float {
        val count = config.segments.size.coerceAtLeast(1)
        val length = zoneLength / count.toFloat()
        return slot * length + length / 2f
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
        const val MARKER_COLOR: Int = 0xFFFFFFFF.toInt()
        const val MARKER_RADIUS_DP = 1.25f
        const val MARKER_INSET_DP = 3f
    }
}
