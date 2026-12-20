package id.my.cryptbrn.edgeflow.ui

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import id.my.cryptbrn.edgeflow.core.config.Defaults
import id.my.cryptbrn.edgeflow.core.gesture.GestureEngine
import id.my.cryptbrn.edgeflow.core.gesture.GestureEvent
import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.AppSettings
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.Segment
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig
import id.my.cryptbrn.edgeflow.core.overlay.FeedbackView
import id.my.cryptbrn.edgeflow.core.overlay.GestureDriver

@Composable
fun TryBox(state: FluidState, modifier: Modifier) {
    val context = LocalContext.current
    val settings = state.settings
    var config = state.triggers[Edge.Bottom]
    if (config == null) {
        config = Defaults.trigger(Edge.Bottom)
    }
    val trigger = config
    val segment = trigger.segments.firstOrNull()

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(TRY_HEIGHT)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        factory = { created ->
            PreviewView(created)
        },
        update = { view ->
            view.feedback.configure(settings)
            val quickIcon = previewIcon(context, state, segment?.quick, settings.accentColor)
            val holdIcon = previewIcon(context, state, segment?.hold, settings.accentColor)
            view.bind(trigger, quickIcon, holdIcon, settings.holdDurationMs.toLong())
        },
    )
}

private class PreviewView(context: Context) : FrameLayout(context) {
    val feedback = FeedbackView(context)
    private val density = resources.displayMetrics.density
    private val slopDp = ViewConfiguration.get(context).scaledTouchSlop / density
    private var driver: GestureDriver? = null
    private var engine: GestureEngine? = null
    private var config: TriggerConfig = Defaults.trigger(Edge.Bottom)
    private var holdMs = AppSettings.DEFAULT_HOLD_DURATION_MS.toLong()
    private var downX = 0f
    private var downY = 0f
    private val holdTimer = Runnable {
        val current = engine
        if (current != null) {
            deliver(current.timer(now()))
        }
    }

    init {
        addView(feedback)
    }

    fun bind(config: TriggerConfig, quickIcon: Drawable?, holdIcon: Drawable?, holdDurationMs: Long) {
        this.config = config
        holdMs = holdDurationMs
        val segment = config.segments.firstOrNull()
        driver = GestureDriver(
            feedback = feedback,
            animationOn = { true },
            iconFor = { spec ->
                previewIconFor(spec, segment, quickIcon, holdIcon)
            },
            onTick = {},
            onAction = {},
            onUnusedTouch = { _, _, _ -> },
        )
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            parent?.requestDisallowInterceptTouchEvent(true)
            return touchDown(event)
        }
        val current = engine
        if (current == null) {
            return false
        }
        if (action == MotionEvent.ACTION_MOVE && current.isTracking()) {
            touchMove(event, current)
            return true
        }
        if (action == MotionEvent.ACTION_UP) {
            engine = null
            removeCallbacks(holdTimer)
            deliver(current.lift(depthOf(event), alongOf(event), 0, 0f, now()))
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            engine = null
            removeCallbacks(holdTimer)
            deliver(current.cancel())
        }
        return true
    }

    private fun touchDown(event: MotionEvent): Boolean {
        val currentDriver = driver
        if (currentDriver == null) {
            return false
        }
        val started = GestureEngine(
            selectDp = GestureEngine.SELECT_DP,
            holdAfterMs = holdMs,
            slopDp = slopDp,
            hasHoldAction = true,
            instantPrimary = false,
            instantSecondary = false,
            snapToZones = config.segments.size > 1,
        )
        engine = started
        started.down(now())
        downX = event.x
        downY = event.y
        currentDriver.begin(config, event.x, event.y, event.x, height.toFloat())
        return true
    }

    private fun touchMove(event: MotionEvent, current: GestureEngine) {
        deliver(current.move(depthOf(event), alongOf(event), 0, 0f, now()))
        armHoldTimer(current)
    }

    private fun depthOf(event: MotionEvent): Float {
        return (downY - event.y) / density
    }

    private fun alongOf(event: MotionEvent): Float {
        return (event.x - downX) / density
    }

    private fun armHoldTimer(current: GestureEngine) {
        val at = current.holdCheckAt()
        removeCallbacks(holdTimer)
        if (at == GestureEngine.NO_TIME) {
            return
        }
        var delay = at - now()
        if (delay < 0L) {
            delay = 0L
        }
        postDelayed(holdTimer, delay)
    }

    private fun deliver(events: List<GestureEvent>) {
        val currentDriver = driver
        if (currentDriver == null) {
            return
        }
        for (event in events) {
            currentDriver.handle(event)
        }
    }

    private fun now(): Long {
        return System.nanoTime() / 1_000_000L
    }

    private fun previewIconFor(
        spec: ActionSpec?,
        segment: Segment?,
        quickIcon: Drawable?,
        holdIcon: Drawable?,
    ): Drawable? {
        if (spec == null) {
            return null
        }
        if (spec == segment?.hold) {
            return holdIcon
        }
        return quickIcon
    }
}

private fun previewIcon(context: Context, state: FluidState, spec: ActionSpec?, tint: Int): Drawable? {
    if (spec == null) {
        return null
    }
    if (!spec.isSet()) {
        return null
    }
    if (spec.action == Action.OpenApp) {
        return previewAppIcon(context, state, spec.data)
    }
    val drawable = context.getDrawable(spec.action.icon)
    if (drawable == null) {
        return null
    }
    val tinted = drawable.mutate()
    tinted.setTint(tint)
    return tinted
}

private fun previewAppIcon(context: Context, state: FluidState, packageName: String): Drawable? {
    for (app in state.apps) {
        val icon = app.icon
        if (app.packageName == packageName && icon != null) {
            return BitmapDrawable(context.resources, icon)
        }
    }
    return null
}

private val TRY_HEIGHT = 240.dp
