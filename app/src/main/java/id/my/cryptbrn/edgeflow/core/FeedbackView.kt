package id.my.cryptbrn.edgeflow.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.Drawable
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.max
import kotlin.math.min

class FeedbackView(context: Context) : View(context) {
    var onShow: (() -> Unit)? = null

    var onIdle: (() -> Unit)? = null

    private var style = AnimationStyle.Fluid
    private var primaryColor: Int = Defaults.PRIMARY_COLOR
    private var accentColor: Int = Defaults.ACCENT_COLOR
    private var showOutline = true
    private var scale = 1f

    private var edge: Edge = Edge.Bottom
    private var anchorX = 0f
    private var anchorY = 0f

    private var fingerDepth = 0f
    private var fingerAlong = 0f

    private val drag = Spring(Spring.SMOOTH_TENSION, Spring.SMOOTH_FRICTION)

    private val lean = Spring(Spring.SMOOTH_TENSION, Spring.SMOOTH_FRICTION)

    private val ball = Spring(Spring.SETTLED_TENSION, Spring.SETTLED_FRICTION)

    private val ballSize = Spring(Spring.SETTLED_TENSION, Spring.SETTLED_FRICTION)
    private val iconAlpha = Spring(Spring.BOUNCY_TENSION, Spring.BOUNCY_FRICTION)
    private val holdMix = Spring(Spring.BOUNCY_TENSION, Spring.BOUNCY_FRICTION)

    private var state = State.Hidden
    private var selected = false
    private var leaveStartedNanos = 0L
    private var primaryIcon: Drawable? = null
    private var secondaryIcon: Drawable? = null

    private var lastFrameNanos = 0L
    private val choreographer = Choreographer.getInstance()
    private val frame = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            step(frameTimeNanos)
        }
    }

    private val density = resources.displayMetrics.density
    private val slopDp = ViewConfiguration.get(context).scaledTouchSlop / density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG)
    private val scrim = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val point = FloatArray(2)

    private var previewConfig: TriggerConfig? = null
    private var previewDriver: GestureDriver? = null
    private var previewEngine: GestureEngine? = null
    private var previewHoldMs = Defaults.HOLD_DURATION_MS.toLong()
    private var previewDownX = 0f
    private var previewDownY = 0f
    private val previewHoldTimer = Runnable {
        val engine = previewEngine
        if (engine != null) {
            for (gestureEvent in engine.timer(System.nanoTime() / 1_000_000L)) {
                previewDriver?.handle(gestureEvent)
            }
        }
    }

    private enum class State {
        Hidden,
        Tracking,
        Leaving,
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        stroke.style = Paint.Style.STROKE
        stroke.strokeJoin = Paint.Join.ROUND
        scrim.color = SCRIM_COLOR
    }

    fun configure(settings: AppSettings) {
        style = settings.animation
        primaryColor = settings.primaryColor
        accentColor = settings.accentColor
        showOutline = settings.showOutline
        scale = Zones.scaleFactor(settings.scale)
    }

    fun begin(edge: Edge, x: Float, y: Float, primaryIcon: Drawable?, secondaryIcon: Drawable?) {
        this.edge = edge
        anchorX = x
        anchorY = y
        this.primaryIcon = primaryIcon
        this.secondaryIcon = secondaryIcon
        fingerDepth = 0f
        fingerAlong = 0f
        drag.snap(0f)
        drag.configure(springTension(), springFriction())
        lean.snap(0f)
        lean.configure(springTension(), springFriction())
        ball.snap(0f)
        ballSize.snap(1f)
        iconAlpha.snap(0f)
        holdMix.snap(0f)
        selected = false
        state = State.Tracking
        lastFrameNanos = 0L
        onShow?.invoke()
        choreographer.removeFrameCallback(frame)
        choreographer.postFrameCallback(frame)
    }

    fun moveTo(depthPx: Float, alongPx: Float) {
        fingerDepth = depthPx
        fingerAlong = alongPx
        applyTargets()
    }

    fun setIcons(primaryIcon: Drawable?, secondaryIcon: Drawable?) {
        this.primaryIcon = primaryIcon
        this.secondaryIcon = secondaryIcon
        selected = true
        iconAlpha.end = 1f
    }

    fun setHolding(holding: Boolean) {
        var target = 0f
        if (holding) {
            target = 1f
        }
        holdMix.end = target
    }

    fun fire() {
        leave()
    }

    fun cancel() {
        leave()
    }

    fun hide() {
        state = State.Hidden
        choreographer.removeFrameCallback(frame)
        removeCallbacks(previewHoldTimer)
        onIdle?.invoke()
    }

    fun startPreview(config: TriggerConfig, quickIcon: Drawable?, holdIcon: Drawable?, holdDurationMs: Long) {
        previewConfig = config
        previewHoldMs = holdDurationMs
        val segment = config.segments.firstOrNull()
        previewDriver = GestureDriver(
            feedback = this,
            animationOn = { true },
            iconFor = { spec ->
                if (spec != null && spec == segment?.hold) {
                    return@GestureDriver holdIcon
                }
                return@GestureDriver quickIcon
            },
            onTick = {},
            onAction = {},
            onUnusedTouch = { _, _, _ -> },
        )
    }

    private fun leave() {
        if (state != State.Tracking) {
            return
        }
        state = State.Leaving
        leaveStartedNanos = System.nanoTime()
        iconAlpha.end = 0f
        holdMix.end = holdMix.value
        if (style == AnimationStyle.Teardrop && selected) {
            ballSize.end = 0f
            ball.end = ball.value + 16f * density * scale
        } else {
            ballSize.end = 1f
            ball.end = 0f
        }
        drag.end = 0f
        lean.end = 0f
    }

    private fun applyTargets() {
        if (state != State.Tracking) {
            return
        }
        val depth = max(0f, fingerDepth)
        if (style == AnimationStyle.Fluid) {
            val maxDrag = scaled(48f, 72f)
            drag.end = min(depth, maxDrag) + max(0f, depth - maxDrag) * 0.2f
            lean.end = fingerAlong * 0.4f
            return
        }
        if (style == AnimationStyle.Bubble) {
            drag.end = min(depth, scaled(24f, 36f))
            lean.end = 0f
            return
        }
        if (style == AnimationStyle.Teardrop) {
            val maxDrag = scaled(48f, 102f)
            drag.end = min(depth, maxDrag) + max(0f, depth - maxDrag) * 0.25f
            lean.end = fingerAlong * 0.1f
            ball.end = drag.end - ballRadius()
            return
        }
        drag.end = min(depth, scaled(24f, 64f))
        lean.end = fingerAlong * 0.5f
    }

    private fun springTension(): Float {
        if (style == AnimationStyle.Bubble) {
            return Spring.BOUNCY_TENSION
        }
        if (style == AnimationStyle.Teardrop) {
            return Spring.SETTLED_TENSION
        }
        return Spring.SMOOTH_TENSION
    }

    private fun springFriction(): Float {
        if (style == AnimationStyle.Bubble) {
            return Spring.BOUNCY_FRICTION
        }
        if (style == AnimationStyle.Teardrop) {
            return Spring.SETTLED_FRICTION
        }
        return Spring.SMOOTH_FRICTION
    }

    private fun step(nowNanos: Long) {
        if (state == State.Hidden) {
            return
        }
        if (lastFrameNanos == 0L) {
            lastFrameNanos = nowNanos
        }
        val seconds = min((nowNanos - lastFrameNanos) / 1_000_000_000f, 0.05f)
        lastFrameNanos = nowNanos

        drag.step(seconds)
        lean.step(seconds)
        ball.step(seconds)
        ballSize.step(seconds)
        iconAlpha.step(seconds)
        holdMix.step(seconds)
        invalidate()

        if (state == State.Leaving && isBackAtTheEdge(nowNanos)) {
            state = State.Hidden
            onIdle?.invoke()
            return
        }
        choreographer.postFrameCallback(frame)
    }

    private fun isBackAtTheEdge(nowNanos: Long): Boolean {
        if (nowNanos - leaveStartedNanos > LEAVE_LIMIT_NANOS) {
            return true
        }
        if (style == AnimationStyle.Bubble && drag.value <= Spring.REST_DISTANCE) {
            return true
        }
        if (!drag.isAtRest() || !lean.isAtRest()) {
            return false
        }
        if (!ball.isAtRest() || !ballSize.isAtRest()) {
            return false
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (state == State.Hidden || style == AnimationStyle.None) {
            return
        }
        val depth = drag.value
        val along = lean.value
        fill.color = primaryColor
        stroke.color = outlineColor()
        stroke.strokeWidth = (0.7f * density).coerceAtLeast(1f)

        var iconX = 0f
        var iconY = 0f
        var iconSide = 0f
        var underScrim = false

        if (style == AnimationStyle.Fluid) {
            val halfBase = scaled(100f, 148f)
            val half = halfBase / 2f
            if (depth > 0.5f) {
                canvas.save()
                canvas.translate(anchorX, anchorY)
                toLocalFrame(canvas, edge)
                path.reset()
                path.moveTo(-halfBase, base)
                path.cubicTo(-halfBase + half, base, along - half, depth, along, depth)
                path.cubicTo(along + half, depth, halfBase - half, base, halfBase, base)
                path.close()
                drawShape(canvas)
                canvas.restore()
            }
            iconX = along * 0.7f
            iconY = depth / 2f
            iconSide = min(depth / 2f, scaled(32f, 48f) / 2f)
        }
        if (style == AnimationStyle.Bubble) {
            val baseHalf = scaled(90f, 164f)
            val half = baseHalf / 2f
            var shoulder = 0.85f
            if (edge == Edge.Top) {
                shoulder = 0.7f
            }
            if (depth > 0.5f) {
                canvas.save()
                canvas.translate(anchorX, anchorY)
                toLocalFrame(canvas, edge)
                path.reset()
                path.moveTo(-baseHalf, base)
                path.cubicTo(-baseHalf + shoulder * half, base, -0.6f * half, depth, 0f, depth)
                path.cubicTo(0.6f * half, depth, baseHalf - shoulder * half, base, baseHalf, base)
                path.close()
                drawShape(canvas)
                canvas.restore()
            }
            iconX = 0f
            iconY = depth / 2f
            iconSide = min(depth / 2f, scaled(24f, 48f) / 2f)
        }
        if (style == AnimationStyle.Teardrop) {
            val reach = scaled(156f, 192f)
            val half = reach / 2f
            val radius = ballRadius()
            val shownRadius = radius * ballSize.value.coerceIn(0f, 1f)
            val tip = -4f * density * scale
            val maxDrag = scaled(48f, 102f)
            var pull = 0f
            if (maxDrag > 0f) {
                pull = (depth / maxDrag).coerceIn(0f, 1f)
            }
            val pinch = half + pull * (-reach * 0.25f - half)
            val wedgeEnd = depth - 1.45f * radius
            stroke.strokeWidth = (1.2f * density).coerceAtLeast(1f)
            if (depth > 0.5f) {
                canvas.save()
                canvas.translate(anchorX, anchorY)
                toLocalFrame(canvas, edge)
                path.reset()
                path.moveTo(along, wedgeEnd)
                path.cubicTo(along + pinch, tip, reach, tip, 0f, tip)
                path.cubicTo(-reach, tip, along - pinch, tip, along, wedgeEnd)
                path.close()
                drawShape(canvas)
                canvas.restore()
            }
            if (shownRadius > 0.3f) {
                canvas.save()
                canvas.translate(anchorX, anchorY)
                toLocalFrame(canvas, edge)
                canvas.drawCircle(along, ball.value, shownRadius, fill)
                if (showOutline) {
                    canvas.drawCircle(along, ball.value, shownRadius, stroke)
                }
                canvas.restore()
            }
            iconX = along
            iconY = ball.value
            iconSide = radius
        }
        if (style == AnimationStyle.Icon) {
            underScrim = true
            iconX = along
            iconY = depth / 2f
            iconSide = max(scaled(24f, 32f), min(depth, scaled(48f, 64f)))
        }

        val alpha = iconAlpha.value.coerceIn(0f, 1f)
        if (iconSide < 2f || alpha < 0.01f) {
            return
        }
        toScreen(iconX, iconY, point)
        if (underScrim) {
            canvas.drawCircle(point[0], point[1], iconSide * 0.85f, scrim)
        }
        val mix = holdMix.value.coerceIn(0f, 1f)
        drawIcon(canvas, primaryIcon, point[0], point[1], iconSide, alpha * (1f - mix))
        drawIcon(canvas, secondaryIcon, point[0], point[1], iconSide, alpha * mix)
    }

    private fun drawShape(canvas: Canvas) {
        canvas.drawPath(path, fill)
        if (showOutline) {
            canvas.drawPath(path, stroke)
        }
    }

    private fun drawIcon(canvas: Canvas, icon: Drawable?, cx: Float, cy: Float, side: Float, alpha: Float) {
        if (icon == null || alpha < 0.01f) {
            return
        }
        val half = (side / 2f).toInt()
        val x = cx.toInt()
        val y = cy.toInt()
        icon.setBounds(x - half, y - half, x + half, y + half)
        icon.alpha = (alpha * 255f).toInt()
        icon.draw(canvas)
    }

    private fun ballRadius(): Float {
        return scaled(40f, 50f) / 2f
    }

    private fun scaled(smallDp: Float, largeDp: Float): Float {
        val t = ((scale - 0.5f) / 0.7f).coerceIn(0f, 1.5f)
        return (smallDp + (largeDp - smallDp) * t) * density
    }

    private fun outlineColor(): Int {
        val luma = (0.299f * Color.red(primaryColor) + 0.587f * Color.green(primaryColor)
            + 0.114f * Color.blue(primaryColor)) / 255f
        if (luma < 0.5f) {
            return 0x1AFFFFFF
        }
        return 0xFF444444.toInt()
    }

    private fun toLocalFrame(canvas: Canvas, edge: Edge) {
        if (edge == Edge.Bottom) {
            canvas.scale(1f, -1f)
            return
        }
        if (edge == Edge.Top) {
            return
        }
        if (edge == Edge.Right) {
            canvas.rotate(90f)
            return
        }
        canvas.rotate(90f)
        canvas.scale(1f, -1f)
    }

    private fun toScreen(x: Float, y: Float, out: FloatArray) {
        if (edge == Edge.Bottom) {
            out[0] = anchorX + x
            out[1] = anchorY - y
            return
        }
        if (edge == Edge.Top) {
            out[0] = anchorX + x
            out[1] = anchorY + y
            return
        }
        if (edge == Edge.Right) {
            out[0] = anchorX - y
            out[1] = anchorY + x
            return
        }
        out[0] = anchorX + y
        out[1] = anchorY + x
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val config = previewConfig
        if (config == null) {
            return super.onTouchEvent(event)
        }
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            val engine = GestureEngine(GestureEngine.SELECT_DP, previewHoldMs, slopDp, true, false, false)
            previewEngine = engine
            engine.down(System.nanoTime() / 1_000_000L)
            previewDownX = event.x
            previewDownY = event.y
            previewDriver?.begin(config, event.x, event.y, event.x, height.toFloat())
            return true
        }
        val engine = previewEngine
        if (engine == null) {
            return false
        }
        val now = System.nanoTime() / 1_000_000L
        if (action == MotionEvent.ACTION_MOVE && engine.isTracking()) {
            val depthDp = (previewDownY - event.y) / density
            val alongDp = (event.x - previewDownX) / density
            for (gestureEvent in engine.move(depthDp, alongDp, 0, 0f, now)) {
                previewDriver?.handle(gestureEvent)
            }
            armHoldTimer(engine, now)
            return true
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(previewHoldTimer)
            previewEngine = null
            val events: List<GestureEvent>
            if (action == MotionEvent.ACTION_UP) {
                events = engine.up(now)
            } else {
                events = engine.cancel()
            }
            for (gestureEvent in events) {
                previewDriver?.handle(gestureEvent)
            }
        }
        return true
    }

    private fun armHoldTimer(engine: GestureEngine, now: Long) {
        val at = engine.holdCheckAt()
        removeCallbacks(previewHoldTimer)
        if (at != GestureEngine.NO_TIME && at > now) {
            postDelayed(previewHoldTimer, at - now)
        }
    }

    private val base: Float
        get() {
            return -density
        }

    companion object {
        const val SCRIM_COLOR = 0x4D000000
        const val LEAVE_LIMIT_NANOS = 900_000_000L
    }
}
