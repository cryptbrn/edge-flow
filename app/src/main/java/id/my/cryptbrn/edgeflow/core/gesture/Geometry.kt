package id.my.cryptbrn.edgeflow.core.gesture

import kotlin.math.roundToInt

data class ZoneRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int
        get() {
            return right - left
        }

    val height: Int
        get() {
            return bottom - top
        }
    }

data class DisplaySize(val width: Int, val height: Int)

data class ScreenInfo(
    val width: Int,
    val height: Int,
    val density: Float,
    val insetTop: Int = 0,
    val insetBottom: Int = 0,
    val insetLeft: Int = 0,
    val insetRight: Int = 0,
    val keyboardTop: Int = height,
    val systemGestureTop: Int = 0,
    val systemGestureBottom: Int = 0,
) {
    fun dp(value: Float): Int {
        return (value * density).roundToInt()
    }
}
