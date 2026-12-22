package id.my.cryptbrn.edgeflow.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.data.BackupFiles
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val files: BackupFiles,
) : ViewModel() {
    private val outcomeFlow = MutableStateFlow<Int?>(null)
    val outcome: StateFlow<Int?> = outcomeFlow

    fun saveTo(uri: Uri) {
        viewModelScope.launch {
            val document = settings.export()
            var message = R.string.backup_saved
            if (!files.write(uri, document)) {
                message = R.string.backup_write_failed
            }
            outcomeFlow.value = message
        }
    }

    fun restoreFrom(uri: Uri) {
        viewModelScope.launch {
            val document = files.read(uri)
            if (document == null) {
                outcomeFlow.value = R.string.backup_read_failed
                return@launch
            }
            if (!settings.restore(document)) {
                outcomeFlow.value = R.string.backup_not_a_backup
                return@launch
            }
            outcomeFlow.value = R.string.backup_restored
        }
    }

    fun outcomeShown() {
        outcomeFlow.value = null
    }
}
