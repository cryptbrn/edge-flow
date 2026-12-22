package id.my.cryptbrn.edgeflow.domain.model

object Defaults {
    val triggers: Map<Edge, TriggerConfig> = Edge.entries.associateWith { edge ->
        trigger(edge)
    }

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

    const val SIDE_THICKNESS = 24
    const val EDGE_THICKNESS = 12

    fun thickness(edge: Edge): Int {
        if (edge == Edge.Left || edge == Edge.Right) {
            return SIDE_THICKNESS
        }
        return EDGE_THICKNESS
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
