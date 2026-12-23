package id.my.cryptbrn.edgeflow.service.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import id.my.cryptbrn.edgeflow.LOG_TAG

internal class TapReplay(
    private val host: OverlayHost,
    private val windows: OverlayWindows,
    private val paramsOf: (TriggerOverlay) -> WindowManager.LayoutParams?,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val replayNow = Runnable {
        replay()
    }
    private val finishNow = Runnable {
        finishAttempt()
    }
    private var trigger: TriggerOverlay? = null
    private var params: WindowManager.LayoutParams? = null
    private var x = 0f
    private var y = 0f
    private var heldMs = 0L
    private var attempt = 0
    private var reflected = false
    private var awaitingResult = false

    fun handOver(strip: TriggerOverlay, x: Float, y: Float, heldMs: Long) {
        val window = paramsOf(strip)
        if (trigger != null || window == null || !strip.isAttachedToWindow) {
            return
        }
        trigger = strip
        params = window
        this.x = x
        this.y = y
        this.heldMs = heldMs
        attempt = 0
        strip.passingThrough = true
        setTouchable(strip, window, false)
        handler.postDelayed(replayNow, FIRST_WAIT_MS)
    }

    fun onReflected() {
        if (trigger == null) {
            return
        }
        reflected = true
    }

    private fun replay() {
        val strip = trigger
        val window = params
        if (strip == null || window == null) {
            return
        }
        if (!strip.isAttachedToWindow) {
            end()
            return
        }
        attempt += 1
        reflected = false
        awaitingResult = true

        val duration = heldMs.coerceIn(MIN_DURATION_MS, MAX_DURATION_MS)
        var accepted = false
        try {
            accepted = host.replayGesture(gestureAt(x, y, duration), callback())
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Could not hand the touch to the app below", e)
        }
        Log.d(
            LOG_TAG,
            "Handed a $duration ms touch at ($x, $y) to the app below: accepted=$accepted",
        )
        if (!accepted) {
            end()
            return
        }

        handler.postDelayed(finishNow, duration + GRACE_MS)
    }

    private fun callback(): AccessibilityService.GestureResultCallback {
        return object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription) {
                Log.d(LOG_TAG, "The app below took the handed touch")
                finishAttempt()
            }

            override fun onCancelled(gestureDescription: GestureDescription) {
                Log.d(LOG_TAG, "The system cancelled the handed touch")
                finishAttempt()
            }
        }
    }

    private fun finishAttempt() {
        handler.removeCallbacks(finishNow)
        if (!awaitingResult) {
            return
        }
        awaitingResult = false
        if (trigger == null) {
            return
        }
        if (!reflected) {
            end()
            return
        }
        if (attempt >= MAX_ATTEMPTS) {
            Log.w(LOG_TAG, "Gave up handing the touch to the app below after $attempt attempts")
            end()
            return
        }
        val wait = RETRY_WAIT_MS * attempt
        handler.postDelayed(replayNow, wait)
    }

    private fun end() {
        handler.removeCallbacks(replayNow)
        handler.removeCallbacks(finishNow)
        awaitingResult = false
        val strip = trigger
        val window = params
        trigger = null
        params = null
        if (strip == null || window == null) {
            return
        }
        strip.passingThrough = false
        if (strip.isAttachedToWindow) {
            setTouchable(strip, window, true)
        }
    }

    private fun gestureAt(x: Float, y: Float, duration: Long): GestureDescription {
        val path = Path()
        path.moveTo(x, y)
        val stroke = GestureDescription.StrokeDescription(path, 0L, duration)
        return GestureDescription.Builder().addStroke(stroke).build()
    }

    private fun setTouchable(
        strip: TriggerOverlay,
        window: WindowManager.LayoutParams,
        touchable: Boolean,
    ) {
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        if (touchable) {
            window.flags = window.flags and flag.inv()
        } else {
            window.flags = window.flags or flag
        }
        windows.move(strip, window)
    }

    private companion object {
        const val MIN_DURATION_MS = 40L
        const val MAX_DURATION_MS = 1500L

        const val FIRST_WAIT_MS = 100L

        const val RETRY_WAIT_MS = 150L
        const val MAX_ATTEMPTS = 3

        const val GRACE_MS = 400L
    }
}
