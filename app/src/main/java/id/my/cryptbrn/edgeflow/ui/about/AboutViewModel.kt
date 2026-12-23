package id.my.cryptbrn.edgeflow.ui.about

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository
import id.my.cryptbrn.edgeflow.ui.UI_STOP_TIMEOUT_MS
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class AboutViewModel @Inject constructor(
    private val systemState: SystemStateRepository,
) : ViewModel() {
    val uiState: StateFlow<AboutUiState> = systemState.serviceEnabled
        .map { enabled ->
            AboutUiState(serviceEnabled = enabled)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(UI_STOP_TIMEOUT_MS),
            AboutUiState(),
        )

    fun serviceSettingsIntents(): List<Intent> {
        return systemState.serviceSettingsIntents()
    }
}
