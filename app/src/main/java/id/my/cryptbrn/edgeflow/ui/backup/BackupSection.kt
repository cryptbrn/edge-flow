package id.my.cryptbrn.edgeflow.ui.backup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.ui.components.SectionIntro
import id.my.cryptbrn.edgeflow.ui.components.SectionTitle

@Composable
internal fun BackupSection(viewModel: BackupViewModel = hiltViewModel()) {
    val outcome by viewModel.outcome.collectAsStateWithLifecycle()
    var chosen by remember { mutableStateOf<Uri?>(null) }
    val save =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(FILE_TYPE),
        ) { uri ->
            if (uri != null) {
                viewModel.saveTo(uri)
            }
        }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            chosen = uri
        }
    }

    SectionTitle(R.string.backup_title)
    SectionIntro(R.string.backup_intro)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = {
                viewModel.outcomeShown()
                save.launch(FILE_NAME)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.backup_save))
        }
        OutlinedButton(
            onClick = {
                viewModel.outcomeShown()
                open.launch(FILE_TYPES)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.backup_restore))
        }
    }
    val shown = outcome
    if (shown != null) {
        Text(
            stringResource(shown),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    val file = chosen
    if (file != null) {
        AlertDialog(
            onDismissRequest = {
                chosen = null
            },
            title = {
                Text(stringResource(R.string.backup_replace_title))
            },
            text = {
                Text(stringResource(R.string.backup_replace_body))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.restoreFrom(file)
                        chosen = null
                    },
                ) {
                    Text(stringResource(R.string.backup_replace_ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        chosen = null
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private const val FILE_TYPE = "application/json"
private const val FILE_NAME = "edgeflow.json"
private val FILE_TYPES =
    arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
