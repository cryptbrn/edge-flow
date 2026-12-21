package id.my.cryptbrn.edgeflow.ui.apps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.AppRuleMode
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp
import id.my.cryptbrn.edgeflow.ui.components.AppIcon
import id.my.cryptbrn.edgeflow.ui.components.SectionIntro
import id.my.cryptbrn.edgeflow.ui.components.SectionTitle
import id.my.cryptbrn.edgeflow.ui.components.SwitchRow

@Composable
fun AppsScreen(viewModel: AppsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    if (uiState.loading) {
        return
    }
    val settings = uiState.settings
    val listing = settings.appRuleMode != AppRuleMode.Everywhere

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
    ) {
        item {
            SectionTitle(R.string.pause_section, Modifier.padding(top = 8.dp, bottom = 0.dp))
        }
        item {
            SwitchRow(
                title = R.string.pause_lock_screen,
                summary = R.string.pause_lock_screen_summary,
                checked = settings.pauseOnLockScreen,
                onCheckedChange = { on ->
                    viewModel.onSettingsChange { current ->
                        current.copy(pauseOnLockScreen = on)
                    }
                },
            )
        }
        item {
            SwitchRow(
                title = R.string.pause_immersive,
                summary = R.string.pause_immersive_summary,
                checked = settings.pauseInImmersiveMode,
                onCheckedChange = { on ->
                    viewModel.onSettingsChange { current ->
                        current.copy(pauseInImmersiveMode = on)
                    }
                },
            )
        }
        item {
            SwitchRow(
                title = R.string.pause_keyboard,
                summary = null,
                checked = settings.pauseWithKeyboard,
                onCheckedChange = { on ->
                    viewModel.onSettingsChange { current ->
                        current.copy(pauseWithKeyboard = on)
                    }
                },
            )
        }
        item {
            SectionTitle(R.string.per_app_section)
            SectionIntro(R.string.per_app_intro)
            RuleModeButtons(
                selected = settings.appRuleMode,
                onSelect = { mode ->
                    viewModel.onSettingsChange { current ->
                        current.copy(appRuleMode = mode)
                    }
                },
            )
        }
        if (listing) {
            item {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    placeholder = { Text(stringResource(R.string.search_apps)) },
                    singleLine = true,
                )
            }
            if (uiState.appsLoading) {
                item {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            }
            if (!uiState.appsLoading && uiState.apps.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.apps_empty_list),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
            items(uiState.apps, key = { app ->
                app.packageName
            }) { app ->
                AppRow(
                    app = app,
                    ticked = app.packageName in settings.listedApps,
                    onTicked = { on ->
                        viewModel.onSettingsChange { current ->
                            current.copy(listedApps = current.listedApps.withApp(app.packageName, on))
                        }
                    },
                )
            }
        }
    }
}

private fun Set<String>.withApp(packageName: String, ticked: Boolean): Set<String> {
    if (ticked) {
        return this + packageName
    }
    return this - packageName
}

@Composable
private fun RuleModeButtons(selected: AppRuleMode, onSelect: (AppRuleMode) -> Unit) {
    val modes = AppRuleMode.entries
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
    ) {
        for ((index, mode) in modes.withIndex()) {
            SegmentedButton(
                selected = selected == mode,
                onClick = {
                    onSelect(mode)
                },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                label = {
                    Text(
                        stringResource(mode.label),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                    )
                },
            )
        }
    }
}

@Composable
private fun AppRow(app: InstalledApp, ticked: Boolean, onTicked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = ticked, role = Role.Checkbox, onValueChange = onTicked)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                app.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Checkbox(checked = ticked, onCheckedChange = null)
    }
}
