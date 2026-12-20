package id.my.cryptbrn.edgeflow.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.Action
import id.my.cryptbrn.edgeflow.core.InstalledApp

private data class ActionGroup(val title: Int, val actions: List<Action>)

private val groups = listOf(
    ActionGroup(
        R.string.group_navigation,
        listOf(Action.Home, Action.Back, Action.Recents, Action.PreviousApp, Action.QuickSwitch),
    ),
    ActionGroup(
        R.string.group_system,
        listOf(
            Action.Notifications,
            Action.QuickSettings,
            Action.PowerDialog,
            Action.Screenshot,
            Action.LockScreen,
            Action.SplitScreen,
            Action.KeyboardPicker,
            Action.VolumePanel,
            Action.RotationLock,
        ),
    ),
    ActionGroup(
        R.string.group_apps,
        listOf(Action.OpenApp, Action.Assistant, Action.VoiceAssistant, Action.VoiceSearch, Action.ToggleGestures),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerScreen(onBack: () -> Unit, onPick: (Action) -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.picker_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            item {
                ActionRow(
                    title = Action.None.label,
                    summary = stringResource(Action.None.description),
                    icon = painterResource(Action.None.icon),
                    onClick = { onPick(Action.None) },
                )
            }
            for (group in groups) {
                item(key = "header_${group.title}") {
                    SectionTitle(group.title, Modifier.padding(horizontal = 0.dp))
                }
                items(group.actions, key = { it.name }) { action ->
                    ActionRow(
                        title = action.label,
                        summary = stringResource(action.description),
                        icon = painterResource(action.icon),
                        onClick = { onPick(action) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerScreen(state: FluidState, onBack: () -> Unit, onPick: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val apps = state.apps
    val filtered = remember(apps, query) {
        val needle = query.trim()
        val found = ArrayList<InstalledApp>()
        for (app in apps) {
            if (needle.isEmpty() || app.label.contains(needle, ignoreCase = true)
                || app.packageName.contains(needle, ignoreCase = true)
            ) {
                found.add(app)
            }
        }
        found
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_picker_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.search_apps)) },
                singleLine = true,
            )
            if (state.appsLoading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (!state.appsLoading && filtered.isEmpty()) {
                Text(
                    stringResource(R.string.no_apps_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(filtered, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onPick(app.packageName) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(app.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
