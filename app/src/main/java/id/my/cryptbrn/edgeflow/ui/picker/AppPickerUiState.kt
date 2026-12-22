package id.my.cryptbrn.edgeflow.ui.picker

import id.my.cryptbrn.edgeflow.domain.model.InstalledApp

data class AppPickerUiState(
        val loading: Boolean = true,
    val query: String = "",

        val apps: List<InstalledApp> = emptyList(),
)
