package id.my.cryptbrn.edgeflow.ui.trigger

import id.my.cryptbrn.edgeflow.domain.model.Defaults
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig

data class TriggerUiState(
        val loading: Boolean = true,
    val trigger: TriggerConfig = Defaults.trigger(Edge.Bottom),

        val gestureNavigation: Boolean = false,

        val apps: List<InstalledApp> = emptyList(),
)
