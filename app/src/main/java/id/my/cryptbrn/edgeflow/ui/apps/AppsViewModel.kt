package id.my.cryptbrn.edgeflow.ui.apps

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.matching
import id.my.cryptbrn.edgeflow.domain.repository.AppRepository
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.ui.UI_STOP_TIMEOUT_MS
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AppsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val settings: SettingsRepository,
    apps: AppRepository,
) : ViewModel() {
    private val query = savedStateHandle.getStateFlow(QUERY_KEY, "")

    val uiState: StateFlow<AppsUiState> = combine(
        settings.config,
        apps.apps,
        query,
    ) { config, loaded, text ->
        AppsUiState(
            loading = false,
            settings = config.settings,
            query = text,
            apps = loaded.orEmpty().matching(text),
            appsLoading = loaded == null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(UI_STOP_TIMEOUT_MS), AppsUiState())

    fun onQueryChange(text: String) {
        savedStateHandle[QUERY_KEY] = text
    }

    fun onSettingsChange(change: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settings.updateSettings(change)
        }
    }

    private companion object {
        const val QUERY_KEY = "query"
    }
}
