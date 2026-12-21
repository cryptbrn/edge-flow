package id.my.cryptbrn.edgeflow.service.overlay

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.WindowInsets
import android.view.WindowManager

internal class KeyboardWatch(
    context: Context,
    private val onChange: (open: Boolean, height: Int) -> Unit,
) {
    private val manager = context.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val check = Runnable {
        check()
    }
    private var running = false
    private var open = false
    private var height = 0

    val available: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun start() {
        if (running || !available) {
            return
        }
        running = true
        handler.post(check)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(check)
    }

    private fun check() {
        if (!running) {
            return
        }
        val insets = manager.maximumWindowMetrics.windowInsets
        val shown = insets.isVisible(WindowInsets.Type.ime())
        var tall = 0
        if (shown) {
            tall = insets.getInsets(WindowInsets.Type.ime()).bottom
        }
        if (shown != open || tall != height) {
            open = shown
            height = tall
            onChange(shown, tall)
        }
        handler.postDelayed(check, INTERVAL_MS)
    }

    private companion object {
        const val INTERVAL_MS = 400L
    }
}
