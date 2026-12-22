package id.my.cryptbrn.edgeflow.ui.look

import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Defaults
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig

data class LookUiState(
        val loading: Boolean = true,
    val settings: AppSettings = AppSettings(),

        val trigger: TriggerConfig = Defaults.trigger(Edge.Bottom),
)
