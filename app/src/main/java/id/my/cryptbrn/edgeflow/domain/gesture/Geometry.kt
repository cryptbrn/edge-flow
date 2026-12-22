package id.my.cryptbrn.edgeflow.domain.gesture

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

data class Edges(val top: Int = 0, val left: Int = 0, val right: Int = 0, val bottom: Int = 0) {
    fun isFullScreen(): Boolean {
        return top == 0
    }

    companion object {
        val NONE = Edges()
    }
}

data class ScreenInfo(
    val width: Int,
    val height: Int,
    val density: Float,
        val clear: Edges = Edges.NONE,
        val keyboardTop: Int = height,

        val gestureNavigation: Boolean = false,
) {
    fun dp(value: Float): Int {
        return (value * density).roundToInt()
    }
}
