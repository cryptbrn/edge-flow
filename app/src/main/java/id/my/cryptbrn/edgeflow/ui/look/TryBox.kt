package id.my.cryptbrn.edgeflow.ui.look

import android.content.Context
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import id.my.cryptbrn.edgeflow.domain.gesture.GestureEngine
import id.my.cryptbrn.edgeflow.domain.gesture.GestureEvent
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Defaults
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import id.my.cryptbrn.edgeflow.ui.feedback.ActionIcons
import id.my.cryptbrn.edgeflow.ui.feedback.FeedbackView
import id.my.cryptbrn.edgeflow.ui.feedback.GestureDriver
import id.my.cryptbrn.edgeflow.ui.feedback.GestureTimer

@Composable
internal fun TryBox(
    settings: AppSettings,
    trigger: TriggerConfig,
    icons: ActionIcons,
    modifier: Modifier,
) {
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(TRY_HEIGHT)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        factory = { context ->
            PreviewView(context, icons)
        },
        update = { view ->
            view.configure(settings, trigger)
        },
    )
}

private class PreviewView(context: Context, private val icons: ActionIcons) : FrameLayout(context) {
    private val feedback = FeedbackView(context)
    private val density = resources.displayMetrics.density
    private val slopDp = ViewConfiguration.get(context).scaledTouchSlop / density
    private val gestureTimer = GestureTimer(this) { events ->
        deliver(events)
    }
    private val driver = GestureDriver(
        feedback = feedback,
        animationOn = { true },
        iconFor = { spec ->
            icons.iconFor(spec, accentColor)
        },
        onTick = {},
        onAction = {},
        onUnusedTouch = { _, _, _ -> },
    )
    private var engine: GestureEngine? = null
    private var trigger: TriggerConfig = Defaults.trigger(Edge.Bottom)
    private var accentColor: Int = AppSettings.DEFAULT_ACCENT_COLOR
    private var holdMs: Long = AppSettings.DEFAULT_HOLD_DURATION_MS.toLong()
    private var downX = 0f
    private var downY = 0f

    init {
        addView(feedback)
    }

    fun configure(settings: AppSettings, trigger: TriggerConfig) {
        feedback.configure(settings)
        accentColor = settings.accentColor
        holdMs = settings.holdDurationMs.toLong()
        this.trigger = trigger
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
            deliver(current.move(depthOf(event), alongOf(event), 0, 0f, event.eventTime))
            gestureTimer.follow(current)
            return true
        }
        if (action == MotionEvent.ACTION_UP) {
            engine = null
            gestureTimer.stop()
            deliver(current.lift(depthOf(event), alongOf(event), 0, 0f, event.eventTime))
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            engine = null
            gestureTimer.stop()
            deliver(current.cancel())
        }
        return true
    }

    private fun touchDown(event: MotionEvent): Boolean {
        val started = GestureEngine(
            selectDp = GestureEngine.SELECT_DP,
            holdAfterMs = holdMs,
            slopDp = slopDp,
            hasHoldAction = true,
            instantPrimary = false,
            instantSecondary = false,
            snapToZones = trigger.segments.size > 1,
        )
        engine = started
        started.down(event.eventTime)
        downX = event.x
        downY = event.y

        driver.begin(trigger, event.x, event.y, event.x, height.toFloat())
        return true
    }

    private fun depthOf(event: MotionEvent): Float {
        return (downY - event.y) / density
    }

    private fun alongOf(event: MotionEvent): Float {
        return (event.x - downX) / density
    }

    private fun deliver(events: List<GestureEvent>) {
        for (event in events) {
            driver.handle(event)
        }
    }
}

private val TRY_HEIGHT = 240.dp
