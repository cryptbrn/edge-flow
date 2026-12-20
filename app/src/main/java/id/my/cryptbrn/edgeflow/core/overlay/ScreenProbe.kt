package id.my.cryptbrn.edgeflow.core.overlay

import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import id.my.cryptbrn.edgeflow.core.gesture.DisplaySize
import id.my.cryptbrn.edgeflow.core.gesture.ScreenInfo

internal class ScreenProbe(
    private val windows: OverlayWindows,
    private val host: OverlayHost,
    private val onChange: () -> Unit,
) {
    private var view: View? = null
    private var insets = Insets()
    private var size = DisplaySize(1, 1)

    fun screen(): ScreenInfo {
        var keyboardTop = size.height
        if (insets.keyboardOpen) {
            keyboardTop = size.height - insets.keyboardHeight
        }
        return ScreenInfo(
            width = size.width,
            height = size.height,
            density = windows.density,
            insetTop = insets.top,
            insetBottom = insets.bottom,
            insetLeft = insets.left,
            insetRight = insets.right,
            keyboardTop = keyboardTop,
        )
    }

    fun start() {
        if (view != null) {
            return
        }
        size = windows.displaySize()
        val probe = View(host.serviceContext)
        probe.setOnApplyWindowInsetsListener { _, reported ->
            onInsets(reported)
            reported
        }
        val params = windows.params()
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        params.width = 1
        params.height = 1
        if (windows.add(probe, params)) {
            view = probe
        }
    }

    fun stop() {
        val probe = view
        if (probe == null) {
            return
        }
        view = null
        windows.remove(probe)
    }

    private fun onInsets(reported: WindowInsets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            readTypes(reported)
        } else {
            readLegacy(reported)
        }
        host.immersive = insets.immersive
        host.keyboardOpen = insets.keyboardOpen
        onChange()
    }

    private fun readTypes(reported: WindowInsets) {
        val bars = reported.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        val keyboard = reported.getInsets(WindowInsets.Type.ime())
        insets = Insets(
            top = bars.top,
            bottom = bars.bottom,
            left = bars.left,
            right = bars.right,
            keyboardOpen = reported.isVisible(WindowInsets.Type.ime()),
            keyboardHeight = keyboard.bottom,
            immersive = !reported.isVisible(WindowInsets.Type.systemBars()),
        )
    }

    @Suppress("DEPRECATION")
    private fun readLegacy(reported: WindowInsets) {
        val bottom = reported.stableInsetBottom
        val keyboardHeight = reported.systemWindowInsetBottom - bottom
        insets = Insets(
            top = reported.systemWindowInsetTop,
            bottom = bottom,
            left = reported.systemWindowInsetLeft,
            right = reported.systemWindowInsetRight,
            keyboardOpen = keyboardHeight > 0,
            keyboardHeight = keyboardHeight,
            immersive = reported.systemWindowInsetTop == 0 && reported.stableInsetTop > 0,
        )
    }

    private class Insets(
        val top: Int = 0,
        val bottom: Int = 0,
        val left: Int = 0,
        val right: Int = 0,
        val keyboardOpen: Boolean = false,
        val keyboardHeight: Int = 0,
        val immersive: Boolean = false,
    )
}
