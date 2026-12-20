package id.my.cryptbrn.edgeflow.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.model.Action

private data class ActionGroup(val title: Int, val actions: List<Action>)

private val groups = listOf(
    ActionGroup(
        title = R.string.group_navigation,
        actions = listOf(Action.Home, Action.Back, Action.Recents, Action.PreviousApp, Action.QuickSwitch),
    ),
    ActionGroup(
        title = R.string.group_system,
        actions = listOf(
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
        title = R.string.group_apps,
        actions = listOf(
            Action.OpenApp,
            Action.Assistant,
            Action.VoiceAssistant,
            Action.VoiceSearch,
            Action.ToggleGestures,
        ),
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
                            painter = painterResource(R.drawable.ic_arrow_back),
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
                    onClick = {
                        onPick(Action.None)
                    },
                )
            }
            for (group in groups) {
                item(key = "header_${group.title}") {
                    SectionTitle(group.title)
                }
                items(group.actions, key = { action ->
                    action.name
                }) { action ->
                    ActionRow(
                        title = action.label,
                        summary = stringResource(action.description),
                        icon = painterResource(action.icon),
                        onClick = {
                            onPick(action)
                        },
                    )
                }
            }
        }
    }
}
