package id.my.cryptbrn.edgeflow.core.config

import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.Segment
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig

object Defaults {
    fun trigger(edge: Edge): TriggerConfig {
        if (edge == Edge.Left) {
            return sideTrigger(edge)
        }
        if (edge == Edge.Right) {
            return sideTrigger(edge)
        }
        if (edge == Edge.Bottom) {
            return bottomTrigger()
        }
        return TriggerConfig(
            edge = edge,
            enabled = false,
            segments = listOf(
                Segment(ActionSpec(Action.Notifications), ActionSpec(Action.QuickSettings)),
            ),
        )
    }

    private fun sideTrigger(edge: Edge): TriggerConfig {
        return TriggerConfig(
            edge = edge,
            location = 100,
            size = 60,
            segments = listOf(
                Segment(ActionSpec(Action.Back), ActionSpec(Action.PreviousApp)),
            ),
        )
    }

    private fun bottomTrigger(): TriggerConfig {
        return TriggerConfig(
            edge = Edge.Bottom,
            location = 50,
            size = 100,
            segments = listOf(
                Segment(ActionSpec(Action.Back)),
                Segment(ActionSpec(Action.Home), ActionSpec(Action.Recents)),
                Segment(ActionSpec(Action.Notifications)),
            ),
        )
    }
}
