package id.my.cryptbrn.edgeflow.ui.picker

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.model.matching
import id.my.cryptbrn.edgeflow.domain.repository.AppRepository
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.ui.UI_STOP_TIMEOUT_MS
import id.my.cryptbrn.edgeflow.ui.navigation.Screen
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AppPickerViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val settings: SettingsRepository,
    apps: AppRepository,
) : ViewModel() {
    private val place = savedStateHandle.toRoute<Screen.AppPicker>()

    private val query = savedStateHandle.getStateFlow(QUERY_KEY, "")

    val uiState: StateFlow<AppPickerUiState> = combine(apps.apps, query) { loaded, text ->
        AppPickerUiState(
            loading = loaded == null,
            query = text,
            apps = loaded.orEmpty().matching(text),
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(UI_STOP_TIMEOUT_MS),
        AppPickerUiState(),
    )

    fun onQueryChange(text: String) {
        savedStateHandle[QUERY_KEY] = text
    }

    fun choose(packageName: String) {
        viewModelScope.launch {
            settings.setAction(
                place.edge,
                place.zone,
                place.slot,
                ActionSpec(Action.OpenApp, packageName),
            )
        }
    }

    private companion object {
        const val QUERY_KEY = "query"
    }
}
