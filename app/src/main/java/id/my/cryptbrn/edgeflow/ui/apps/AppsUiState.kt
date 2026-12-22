package id.my.cryptbrn.edgeflow.ui.apps

import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp

data class AppsUiState(
        val loading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val query: String = "",

        val apps: List<InstalledApp> = emptyList(),

        val appsLoading: Boolean = false,
)
