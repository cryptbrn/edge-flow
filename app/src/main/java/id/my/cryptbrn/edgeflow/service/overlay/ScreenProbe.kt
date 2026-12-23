package id.my.cryptbrn.edgeflow.service.overlay

import android.content.Context
import android.graphics.Insets
import android.os.Build
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import id.my.cryptbrn.edgeflow.LOG_TAG
import id.my.cryptbrn.edgeflow.domain.gesture.Edges
import id.my.cryptbrn.edgeflow.domain.gesture.ScreenInfo
import id.my.cryptbrn.edgeflow.domain.gesture.clearEdges

internal class ScreenProbe(
    private val context: Context,
    private val windows: OverlayWindows,
    private val isGestureNavigation: () -> Boolean,
    private val onChange: () -> Unit,
) {
    private val keyboardWatch = KeyboardWatch(context) { open, height ->
        keyboard = Keyboard(open = open, height = height)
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
            gestureNavigation = isGestureNavigation(),
        )
    }

    fun isFullScreen(): Boolean {
        return clear.isFullScreen()
    }

    fun isKeyboardOpen(): Boolean {
        return keyboard.open
    }

    fun start() {
        if (view != null) {
            return
        }
        val probe = View(context)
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
        Log.d(LOG_TAG, "Screen: kept clear $clear")
        onChange()
    }

    private fun readTypes(reported: WindowInsets) {
        val cutout = edgesOf(reported.getInsets(WindowInsets.Type.displayCutout()))
        val gestures = edgesOf(reported.getInsets(WindowInsets.Type.systemGestures()))
        val mandatory = edgesOf(reported.getInsets(WindowInsets.Type.mandatorySystemGestures()))
        clear = clearEdges(cutout, gestures, mandatory, barOnSides = !isGestureNavigation())
    }

    private fun edgesOf(insets: Insets): Edges {
        return Edges(
            top = insets.top,
            left = insets.left,
            right = insets.right,
            bottom = insets.bottom,
        )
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
}
