package id.my.cryptbrn.edgeflow.core.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.WindowManager

internal class TapReplay(
    private val host: OverlayHost,
    private val windows: OverlayWindows,
    private val paramsOf: (TriggerOverlay) -> WindowManager.LayoutParams?,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val choreographer = Choreographer.getInstance()
    private var active = false

    fun isBusy(): Boolean {
        return active
    }

    fun handOver(trigger: TriggerOverlay, x: Float, y: Float, heldMs: Long) {
        val params = paramsOf(trigger)
        if (active || params == null || !trigger.isAttachedToWindow) {
            return
        }
        active = true
        trigger.passingThrough = true
        setTouchable(trigger, params, false)
        choreographer.postFrameCallback {
            choreographer.postFrameCallback {
                replay(trigger, params, x, y, heldMs)
            }
        }
    }

    private fun replay(
        trigger: TriggerOverlay,
        params: WindowManager.LayoutParams,
        x: Float,
        y: Float,
        heldMs: Long,
    ) {
        if (!trigger.isAttachedToWindow) {
            end(trigger, params)
            return
        }
        val duration = heldMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
        var accepted = false
        try {
            accepted = host.replayGesture(gestureAt(x, y, duration), callback(trigger, params))
        } catch (e: Exception) {
            Log.w(TAG, "Could not hand the touch to the app below", e)
        }
        if (!accepted) {
            end(trigger, params)
            return
        }
        handler.postDelayed(
            {
                end(trigger, params)
            },
            duration + GRACE_MS,
        )
    }

    private fun gestureAt(x: Float, y: Float, duration: Long): GestureDescription {
        val path = Path()
        path.moveTo(x, y)
        val stroke = GestureDescription.StrokeDescription(path, 0L, duration)
        return GestureDescription.Builder().addStroke(stroke).build()
    }

    private fun callback(
        trigger: TriggerOverlay,
        params: WindowManager.LayoutParams,
    ): AccessibilityService.GestureResultCallback {
        return object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription) {
                end(trigger, params)
            }

            override fun onCancelled(gestureDescription: GestureDescription) {
                end(trigger, params)
            }
        }
    }

    private fun end(trigger: TriggerOverlay, params: WindowManager.LayoutParams) {
        if (!active) {
            return
        }
        active = false
        trigger.passingThrough = false
        if (trigger.isAttachedToWindow) {
            setTouchable(trigger, params, true)
        }
    }

    private fun setTouchable(trigger: TriggerOverlay, params: WindowManager.LayoutParams, touchable: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        if (touchable) {
            params.flags = params.flags and flag.inv()
        } else {
            params.flags = params.flags or flag
        }
        windows.move(trigger, params)
    }

    companion object {
        private const val TAG = "EdgeFlow"

        const val MIN_DURATION_MS = 10L
        const val MAX_DURATION_MS = 1500L

        const val GRACE_MS = 400L
    }
}
