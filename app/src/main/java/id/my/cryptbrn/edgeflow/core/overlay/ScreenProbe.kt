package id.my.cryptbrn.edgeflow.core.overlay

import android.os.Build
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import id.my.cryptbrn.edgeflow.core.gesture.Edges
import id.my.cryptbrn.edgeflow.core.gesture.ScreenInfo
import id.my.cryptbrn.edgeflow.core.gesture.clearEdges
import id.my.cryptbrn.edgeflow.core.gesture.usesGestureNavigation

internal class ScreenProbe(
    private val windows: OverlayWindows,
    private val host: OverlayHost,
    private val onChange: () -> Unit,
) {
    private val keyboardWatch = KeyboardWatch(host.serviceContext) { open, height ->
        keyboard = Keyboard(open = open, height = height)
        host.keyboardOpen = open
        onChange()
    }
    private var view: View? = null
    private var clear = Edges.NONE
    private var keyboard = Keyboard()

    fun screen(): ScreenInfo {
        val size = windows.displaySize()
        var keyboardTop = size.height
        if (keyboard.open) {
            keyboardTop = size.height - keyboard.height
        }
        return ScreenInfo(
            width = size.width,
            height = size.height,
            density = windows.density,
            clear = clear,
            keyboardTop = keyboardTop,
            gestureNavigation = hasGestureNavigation(),
        )
    }

    fun start() {
        if (view != null) {
            return
        }
        val probe = View(host.serviceContext)
        probe.setOnApplyWindowInsetsListener { _, reported ->
            onInsets(reported)
            reported
        }
        val params = windows.params()
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        params.width = WindowManager.LayoutParams.MATCH_PARENT
        params.height = WindowManager.LayoutParams.MATCH_PARENT
        if (windows.add(probe, params)) {
            view = probe
        }
        keyboardWatch.start()
    }

    fun stop() {
        keyboardWatch.stop()
        val probe = view
        if (probe == null) {
            return
        }
        view = null
        windows.remove(probe)
    }

    fun setScreenOn(on: Boolean) {
        if (on) {
            keyboardWatch.start()
        } else {
            keyboardWatch.stop()
        }
    }

    private fun onInsets(reported: WindowInsets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            readTypes(reported)
        } else {
            readLegacy(reported)
        }
        host.immersive = clear.isFullScreen()
        Log.d(TAG, "Screen: kept clear $clear")
        onChange()
    }

    private fun readTypes(reported: WindowInsets) {
        val cutout = edgesOf(reported.getInsets(WindowInsets.Type.displayCutout()))
        val gestures = edgesOf(reported.getInsets(WindowInsets.Type.systemGestures()))
        val mandatory = edgesOf(reported.getInsets(WindowInsets.Type.mandatorySystemGestures()))
        clear = clearEdges(cutout, gestures, mandatory, barOnSides = !hasGestureNavigation())
    }

    private fun edgesOf(insets: android.graphics.Insets): Edges {
        return Edges(top = insets.top, left = insets.left, right = insets.right, bottom = insets.bottom)
    }

    private fun hasGestureNavigation(): Boolean {
        return host.serviceContext.usesGestureNavigation()
    }

    @Suppress("DEPRECATION")
    private fun readLegacy(reported: WindowInsets) {
        val bar = reported.stableInsetBottom
        val keyboardHeight = reported.systemWindowInsetBottom - bar
        clear = Edges(
            top = reported.systemWindowInsetTop,
            left = reported.systemWindowInsetLeft,
            right = reported.systemWindowInsetRight,
            bottom = bar,
        )
        keyboard = Keyboard(open = keyboardHeight > 0, height = keyboardHeight)
    }

    private class Keyboard(val open: Boolean = false, val height: Int = 0)

    companion object {
        private const val TAG = "EdgeFlow"
    }
}
