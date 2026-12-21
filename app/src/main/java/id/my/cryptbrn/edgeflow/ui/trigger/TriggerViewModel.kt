package id.my.cryptbrn.edgeflow.ui.trigger

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import id.my.cryptbrn.edgeflow.domain.repository.AppRepository
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository
import id.my.cryptbrn.edgeflow.ui.UI_STOP_TIMEOUT_MS
import id.my.cryptbrn.edgeflow.ui.navigation.Screen
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TriggerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val settings: SettingsRepository,
    apps: AppRepository,
    private val systemState: SystemStateRepository,
) : ViewModel() {
    private val edge: Edge = savedStateHandle.toRoute<Screen.Trigger>().edge

    val uiState: StateFlow<TriggerUiState> = combine(settings.config, apps.apps) { config, loaded ->
        TriggerUiState(
            loading = false,
            trigger = config.trigger(edge),
            gestureNavigation = systemState.isGestureNavigation(),
            apps = loaded.orEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(UI_STOP_TIMEOUT_MS), TriggerUiState())

    fun onTriggerChange(change: (TriggerConfig) -> TriggerConfig) {
        viewModelScope.launch {
            settings.updateTrigger(edge, change)
        }
    }
}
