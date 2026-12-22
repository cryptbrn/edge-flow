package id.my.cryptbrn.edgeflow.domain.gesture

import kotlin.math.roundToInt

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
