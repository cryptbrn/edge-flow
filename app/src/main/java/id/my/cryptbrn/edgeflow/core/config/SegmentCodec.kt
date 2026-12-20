package id.my.cryptbrn.edgeflow.core.config

import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.Segment
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig

internal object SegmentCodec {
    private const val ZONE_SEPARATOR = ";"
    private const val ACTION_SEPARATOR = "|"
    private const val DATA_SEPARATOR = ","

    fun encode(segments: List<Segment>): String {
        val text = StringBuilder()
        for (segment in segments) {
            if (text.isNotEmpty()) {
                text.append(ZONE_SEPARATOR)
            }
            appendSpec(text, segment.quick)
            text.append(ACTION_SEPARATOR)
            appendSpec(text, segment.hold)
        }
        return text.toString()
    }

    fun decode(raw: String?, fallback: List<Segment>): List<Segment> {
        if (raw.isNullOrBlank()) {
            return fallback
        }
        val result = ArrayList<Segment>()
        for (zone in raw.split(ZONE_SEPARATOR)) {
            if (zone.isEmpty()) {
                continue
            }
            val sides = zone.split(ACTION_SEPARATOR)
            result.add(Segment(decodeSpec(sides.getOrNull(0)), decodeSpec(sides.getOrNull(1))))
        }
        if (result.isEmpty()) {
            return fallback
        }
        return result.take(TriggerConfig.MAX_SEGMENTS)
    }

    private fun appendSpec(text: StringBuilder, spec: ActionSpec) {
        text.append(spec.action.name)
        text.append(DATA_SEPARATOR)
        text.append(spec.data)
    }

    private fun decodeSpec(raw: String?): ActionSpec {
        if (raw == null) {
            return ActionSpec()
        }
        val comma = raw.indexOf(DATA_SEPARATOR)
        if (comma < 0) {
            return ActionSpec(Action.fromName(raw))
        }
        return ActionSpec(Action.fromName(raw.substring(0, comma)), raw.substring(comma + 1))
    }
}
