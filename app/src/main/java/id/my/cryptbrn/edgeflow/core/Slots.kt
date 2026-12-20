package id.my.cryptbrn.edgeflow.core

enum class Slot {
    Quick,

    Hold,

    SwipeStart,

    SwipeEnd,
}

internal fun TriggerConfig.withZoneCount(count: Int): TriggerConfig {
    val wanted = count.coerceIn(1, SegmentCodec.MAX_SEGMENTS)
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
