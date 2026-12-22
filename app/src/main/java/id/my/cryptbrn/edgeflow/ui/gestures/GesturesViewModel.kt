package id.my.cryptbrn.edgeflow.ui.gestures

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.repository.AppRepository
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository
import id.my.cryptbrn.edgeflow.ui.UI_STOP_TIMEOUT_MS
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class GesturesViewModel @Inject constructor(
    private val settings: SettingsRepository,
    apps: AppRepository,
    private val systemState: SystemStateRepository,
) : ViewModel() {
    val uiState: StateFlow<GesturesUiState> = combine(
        settings.config,
        apps.apps,
        systemState.serviceEnabled,
    ) { config, loaded, serviceEnabled ->
        GesturesUiState(
            loading = false,
            serviceEnabled = serviceEnabled,
            settings = config.settings,
            triggers = Edge.entries.map(config::trigger),
            apps = loaded.orEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(UI_STOP_TIMEOUT_MS), GesturesUiState())

    fun onGesturesEnabledChange(enabled: Boolean) {
        updateSettings { current ->
            current.copy(enabled = enabled)
        }
    }

    fun onTriggerEnabledChange(edge: Edge, enabled: Boolean) {
        viewModelScope.launch {
            settings.updateTrigger(edge) { trigger ->
                trigger.copy(enabled = enabled)
            }
        }
    }

    fun onHoldDurationChange(ms: Int) {
        updateSettings { current ->
            current.copy(holdDurationMs = ms)
        }
    }

    fun serviceSettingsIntents(): List<Intent> {
        return systemState.serviceSettingsIntents()
    }

    private fun updateSettings(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settings.updateSettings(change)
        }
    }
}
