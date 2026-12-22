package id.my.cryptbrn.edgeflow.ui.gestures

import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig

data class GesturesUiState(
        val loading: Boolean = true,

        val serviceEnabled: Boolean = false,
    val settings: AppSettings = AppSettings(),

        val triggers: List<TriggerConfig> = emptyList(),

        val apps: List<InstalledApp> = emptyList(),
)
