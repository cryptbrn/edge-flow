package id.my.cryptbrn.edgeflow.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AppConfig(
    val settings: AppSettings = AppSettings(),

        val triggers: Map<Edge, TriggerConfig> = Defaults.triggers,
) {
    fun trigger(edge: Edge): TriggerConfig {
        val stored = triggers[edge]
        if (stored == null) {
            return Defaults.trigger(edge)
        }
        return stored
    }
}
