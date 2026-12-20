package id.my.cryptbrn.edgeflow.core

import kotlin.math.max
import kotlin.math.min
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

data class ScreenInfo(
    val width: Int,
    val height: Int,
    val density: Float,
    val insetTop: Int = 0,
    val insetBottom: Int = 0,
    val insetLeft: Int = 0,
    val insetRight: Int = 0,
    val keyboardTop: Int = height,
) {
    fun dp(value: Float): Int {
        return (value * density).roundToInt()
    }
}

object Zones {
    const val MIN_SIZE = 15
    const val MAX_SIZE = 100
    const val MIN_THICKNESS = 4
    const val MAX_THICKNESS = 36
    const val MIN_SCALE = 50
    const val MAX_SCALE = 150

    const val SIDE_MARGIN_DP = 24f

    const val BAR_MARGIN_DP = 8f

    fun lengthShare(size: Int): Float {
        return clamp(size, MIN_SIZE, MAX_SIZE) / 100f
    }

    fun thicknessDp(thickness: Int): Float {
        return clamp(thickness, MIN_THICKNESS, MAX_THICKNESS).toFloat()
    }

    fun alpha(opacity: Int): Int {
        return (255 * clamp(opacity, 0, 100) / 100f).roundToInt()
    }

    fun scaleFactor(scale: Int): Float {
        return clamp(scale, MIN_SCALE, MAX_SCALE) / 100f
    }

    fun usableArea(screen: ScreenInfo): ZoneRect {
        val bottom = min(screen.height - screen.insetBottom, screen.keyboardTop)
        val top = min(screen.insetTop, bottom)
        val right = min(screen.width - screen.insetRight, screen.width)
        val left = min(screen.insetLeft, right)
        return ZoneRect(left, top, right, bottom)
    }

    fun reachableArea(screen: ScreenInfo): ZoneRect {
        val area = usableArea(screen)
        val side = screen.dp(SIDE_MARGIN_DP)
        val bar = screen.dp(BAR_MARGIN_DP)
        return ZoneRect(
            left = min(area.left + side, area.right),
            top = min(area.top + bar, area.bottom),
            right = max(area.right - side, area.left),
            bottom = max(area.bottom - bar, area.top),
        )
    }

    fun zoneRect(edge: Edge, trigger: TriggerConfig, screen: ScreenInfo): ZoneRect {
        val area = usableArea(screen)
        val reach = reachableArea(screen)
        val depth = screen.dp(thicknessDp(trigger.thickness))
        if (edge.isHorizontal()) {
            val length = (reach.width * lengthShare(trigger.size)).roundToInt().coerceAtLeast(1)
            val start = reach.left + startOffset(reach.width, length, trigger.location)
            val top = area.bottom - depth
            if (edge == Edge.Top) {
                return ZoneRect(start, area.top, start + length, area.top + depth)
            }
            return ZoneRect(start, top, start + length, area.bottom)
        }
        val length = (reach.height * lengthShare(trigger.size)).roundToInt().coerceAtLeast(1)
        val start = reach.top + startOffset(reach.height, length, trigger.location)
        val left = area.right - depth
        if (edge == Edge.Left) {
            return ZoneRect(area.left, start, area.left + depth, start + length)
        }
        return ZoneRect(left, start, area.right, start + length)
    }

    internal fun startOffset(span: Int, length: Int, location: Int): Int {
        val free = span - length
        if (free <= 0) {
            return 0
        }
        val wanted = (free * clamp(location, 0, 100) / 100f).roundToInt()
        return wanted.coerceIn(0, free)
    }

    private fun clamp(value: Int, low: Int, high: Int): Int {
        return max(low, min(high, value))
    }
}
