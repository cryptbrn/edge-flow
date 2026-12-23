package id.my.cryptbrn.edgeflow.ui.look

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.ui.UI_STOP_TIMEOUT_MS
import id.my.cryptbrn.edgeflow.ui.feedback.ActionIcons
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LookViewModel @Inject constructor(
    private val settings: SettingsRepository,
    val actionIcons: ActionIcons,
) : ViewModel() {
    val uiState: StateFlow<LookUiState> = settings.config
        .map { config ->
            LookUiState(
                loading = false,
                settings = config.settings,
                trigger = config.trigger(Edge.Bottom),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(UI_STOP_TIMEOUT_MS), LookUiState())

    fun onSettingsChange(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settings.updateSettings(change)
        }
    }
}
