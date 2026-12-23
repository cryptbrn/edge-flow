package id.my.cryptbrn.edgeflow.ui.picker

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.ui.navigation.Screen
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class ActionPickerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val settings: SettingsRepository,
) : ViewModel() {
    private val place = savedStateHandle.toRoute<Screen.ActionPicker>()

    fun choose(action: Action) {
        viewModelScope.launch {
            settings.setAction(place.edge, place.zone, place.slot, ActionSpec(action))
        }
    }
}
