package id.my.cryptbrn.edgeflow.core

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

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

    var holdDurationMs: Long = Defaults.HOLD_DURATION_MS.toLong()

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
        marker.color = 0xFFFFFFFF.toInt()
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
        val radius = 1.25f * density
        val inset = 3f * density
        if (config.edge.isHorizontal()) {
            markerShape.set(inset, height - inset - 2f * radius, width - inset, height - inset)
        } else {
            val x: Float
            if (config.edge == Edge.Left) {
                x = inset
            } else {
                x = width - inset - 2f * radius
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
            val currentHost = host
            if (currentHost == null || !currentHost.isInteractive()) {
                engine = null
                return false
            }
            pointerId = event.getPointerId(0)
            downX = event.rawX
            downY = event.rawY
            val trigger = config
            var select = GestureEngine.SELECT_DP
            if (trigger.instantPrimary) {
                select = GestureEngine.SELECT_INSTANT_DP
            }
            val segments = trigger.segments
            var hasHold = false
            if (segments.isNotEmpty()) {
                hasHold = segments[zoneOf(event.rawX, event.rawY)].hold.isSet()
            }
            val started = GestureEngine(
                select,
                holdDurationMs,
                slopDp,
                hasHold,
                trigger.instantPrimary,
                trigger.instantSecondary,
            )
            engine = started
            started.down(event.eventTime)
            currentHost.onGestureStart(this, downX, downY)
            return true
        }

        val current = engine
        if (current == null || !current.isTracking()) {
            return false
        }
        if (action == MotionEvent.ACTION_MOVE) {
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
            if (config.edge.isHorizontal()) {
                centerPx = zone.left + slotCenter(zone.width, slot) - downX
            } else {
                centerPx = zone.top + slotCenter(zone.height, slot) - downY
            }
            deliver(current.move(depthPx / density, alongPx / density, slot, centerPx / density, event.eventTime))
            val zones = config.segments
            val chosen = current.slot
            current.hasHoldAction = chosen >= 0 && chosen < zones.size && zones[chosen].hold.isSet()
            armHoldTimer(current)
            finishIfOver()
            return true
        }
        if (action == MotionEvent.ACTION_POINTER_UP && event.getPointerId(event.actionIndex) != pointerId) {
            return true
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            engine = null
            removeCallbacks(holdTimer)
            deliver(current.up(event.eventTime))
            host?.onGestureEnd(this)
            return false
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            engine = null
            removeCallbacks(holdTimer)
            deliver(current.cancel())
            host?.onGestureEnd(this)
            return false
        }
        return true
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
        if (at != GestureEngine.NO_TIME) {
            val delay = at - SystemClock.uptimeMillis()
            if (delay > 0L) {
                postDelayed(holdTimer, delay)
            } else {
                postDelayed(holdTimer, 0L)
            }
        }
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
}
