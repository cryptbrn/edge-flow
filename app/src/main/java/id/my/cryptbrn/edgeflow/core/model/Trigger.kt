package id.my.cryptbrn.edgeflow.core.model

import id.my.cryptbrn.edgeflow.R

enum class Edge(
    val label: Int,
    val alongStart: Int,
    val alongEnd: Int,
    val alongStartHint: Int,
    val alongEndHint: Int,
) {
    Bottom(R.string.edge_bottom, R.string.swipe_left, R.string.swipe_right, R.string.along_summary_left, R.string.along_summary_right),

    Left(R.string.edge_left, R.string.swipe_up, R.string.swipe_down, R.string.along_summary_up, R.string.along_summary_down),

    Right(R.string.edge_right, R.string.swipe_up, R.string.swipe_down, R.string.along_summary_up, R.string.along_summary_down),

    Top(R.string.edge_top, R.string.swipe_left, R.string.swipe_right, R.string.along_summary_left, R.string.along_summary_right);

    fun isHorizontal(): Boolean {
        if (this == Bottom) {
            return true
        }
        return this == Top
    }
}

data class Segment(
    val quick: ActionSpec = ActionSpec(),

    val hold: ActionSpec = ActionSpec(),
) {
    fun hasAction(): Boolean {
        if (quick.isSet()) {
            return true
        }
        return hold.isSet()
    }
}

data class TriggerConfig(
    val edge: Edge,
    val enabled: Boolean = true,

    val location: Int = DEFAULT_LOCATION,

    val size: Int = DEFAULT_SIZE,

    val thickness: Int = DEFAULT_THICKNESS,

    val opacity: Int = DEFAULT_OPACITY,

    val coverBar: Boolean = true,

    val instantPrimary: Boolean = false,

    val instantSecondary: Boolean = false,

    val swipeStart: ActionSpec = ActionSpec(),

    val swipeEnd: ActionSpec = ActionSpec(),

    val segments: List<Segment> = listOf(Segment()),
) {
    fun hasAction(): Boolean {
        if (swipeStart.isSet()) {
            return true
        }
        if (swipeEnd.isSet()) {
            return true
        }
        for (segment in segments) {
            if (segment.hasAction()) {
                return true
            }
        }
        return false
    }

    fun segmentAt(offset: Float, zoneLength: Int): Int {
        val count = segments.size
        if (count == 0 || zoneLength <= 0) {
            return 0
        }
        val index = (offset / (zoneLength.toFloat() / count)).toInt()
        return index.coerceIn(0, count - 1)
    }

    companion object {
        const val DEFAULT_LOCATION = 50
        const val DEFAULT_SIZE = 100
        const val DEFAULT_THICKNESS = 12
        const val DEFAULT_OPACITY = 0

        const val MAX_SEGMENTS = 4
    }
}

enum class Slot {
    Quick,

    Hold,

    SwipeStart,

    SwipeEnd,
}

internal fun TriggerConfig.withZoneCount(count: Int): TriggerConfig {
    var wanted = count
    if (wanted < 1) {
        wanted = 1
    }
    if (wanted > TriggerConfig.MAX_SEGMENTS) {
        wanted = TriggerConfig.MAX_SEGMENTS
    }
    val zones = ArrayList<Segment>()
    for (index in 0 until wanted) {
        if (index < segments.size) {
            zones.add(segments[index])
        } else {
            zones.add(Segment())
        }
    }
    return copy(segments = zones)
}

internal fun TriggerConfig.withAction(zone: Int, slot: Slot, spec: ActionSpec): TriggerConfig {
    if (slot == Slot.SwipeStart) {
        return copy(swipeStart = spec)
    }
    if (slot == Slot.SwipeEnd) {
        return copy(swipeEnd = spec)
    }
    if (zone < 0 || zone >= segments.size) {
        return this
    }
    val zones = ArrayList(segments)
    val current = zones[zone]
    if (slot == Slot.Quick) {
        zones[zone] = current.copy(quick = spec)
    } else {
        zones[zone] = current.copy(hold = spec)
    }
    return copy(segments = zones)
}
