package id.my.cryptbrn.edgeflow.domain.gesture

import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import id.my.cryptbrn.edgeflow.domain.model.depth
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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
        val bottom = min(screen.height - screen.clear.bottom, screen.keyboardTop)
        val top = min(screen.clear.top, bottom)
        val right = min(screen.width - screen.clear.right, screen.width)
        val left = min(screen.clear.left, right)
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
        val depth = screen.dp(thicknessDp(trigger.depth))
        if (edge.isHorizontal()) {
            val length = (reach.width * lengthShare(trigger.size)).roundToInt().coerceAtLeast(1)
            val start = reach.left + startOffset(reach.width, length, trigger.location)
            if (edge == Edge.Top) {
                return ZoneRect(start, area.top, start + length, area.top + depth)
            }
            val bottom = bottomEdge(screen, trigger)
            return ZoneRect(start, bottom - depth, start + length, bottom)
        }
        val length = (reach.height * lengthShare(trigger.size)).roundToInt().coerceAtLeast(1)
        val start = reach.top + startOffset(reach.height, length, trigger.location)
        val left = area.right - depth
        if (edge == Edge.Left) {
            return ZoneRect(area.left, start, area.left + depth, start + length)
        }
        return ZoneRect(left, start, area.right, start + length)
    }

    internal fun bottomEdge(screen: ScreenInfo, trigger: TriggerConfig): Int {
        var bottom = screen.height
        if (!trigger.coverBar || screen.gestureNavigation) {
            bottom = screen.height - screen.clear.bottom
        }
        return min(bottom, screen.keyboardTop)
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

internal fun clearEdges(cutout: Edges, gestures: Edges, mandatory: Edges, barOnSides: Boolean): Edges {
    var left = cutout.left
    var right = cutout.right
    if (barOnSides) {
        left = max(left, gestures.left, mandatory.left)
        right = max(right, gestures.right, mandatory.right)
    }
    return Edges(
        top = max(cutout.top, gestures.top, mandatory.top),
        left = left,
        right = right,
        bottom = max(cutout.bottom, gestures.bottom, mandatory.bottom),
    )
}

private fun max(first: Int, second: Int, third: Int): Int {
    return max(first, max(second, third))
}
