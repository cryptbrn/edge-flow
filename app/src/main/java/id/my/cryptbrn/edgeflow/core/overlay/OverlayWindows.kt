package id.my.cryptbrn.edgeflow.core.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import id.my.cryptbrn.edgeflow.core.gesture.DisplaySize

internal class OverlayWindows(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    val density: Float = context.resources.displayMetrics.density

    fun displaySize(): DisplaySize {
        val manager = context.getSystemService(DisplayManager::class.java)
        if (manager == null) {
            return DisplaySize(1, 1)
        }
        val display = manager.getDisplay(Display.DEFAULT_DISPLAY)
        if (display == null) {
            return DisplaySize(1, 1)
        }
        val mode = display.mode
        var width = mode.physicalWidth
        var height = mode.physicalHeight
        val sideways = display.rotation == Surface.ROTATION_90 || display.rotation == Surface.ROTATION_270
        if (sideways) {
            val turned = width
            width = height
            height = turned
        }
        return DisplaySize(width, height)
    }

    fun watchDisplay(onChanged: () -> Unit) {
        val manager = context.getSystemService(DisplayManager::class.java)
        if (manager == null) {
            return
        }
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {
            }

            override fun onDisplayRemoved(displayId: Int) {
            }

            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) {
                    onChanged()
                }
            }
        }
        manager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        displayListener = listener
    }

    fun stopWatchingDisplay() {
        val listener = displayListener
        val manager = context.getSystemService(DisplayManager::class.java)
        if (listener == null || manager == null) {
            return
        }
        manager.unregisterDisplayListener(listener)
        displayListener = null
    }

    private var displayListener: DisplayManager.DisplayListener? = null

    @SuppressLint("RtlHardcoded")
    fun params(): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_SPLIT_TOUCH
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.LEFT or Gravity.TOP
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        params.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            params.setFitInsetsTypes(0)
        }
        return params
    }

    fun add(view: View, params: WindowManager.LayoutParams): Boolean {
        try {
            windowManager.addView(view, params)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Could not add a window", e)
            return false
        }
    }

    fun move(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: IllegalArgumentException) {
        }
    }

    fun remove(view: View) {
        try {
            windowManager.removeViewImmediate(view)
        } catch (e: IllegalArgumentException) {
        }
    }

    companion object {
        private const val TAG = "EdgeFlow"
    }
}
