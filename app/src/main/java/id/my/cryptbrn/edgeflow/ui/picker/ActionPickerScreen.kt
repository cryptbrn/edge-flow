package id.my.cryptbrn.edgeflow.ui.picker

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.ui.components.ActionRow
import id.my.cryptbrn.edgeflow.ui.components.PageTopBar
import id.my.cryptbrn.edgeflow.ui.components.SectionTitle

private data class ActionGroup(val title: Int, val actions: List<Action>)

private val groups = listOf(
    ActionGroup(
        title = R.string.group_navigation,
        actions = listOf(
            Action.Home,
            Action.Back,
            Action.Recents,
            Action.PreviousApp,
            Action.QuickSwitch,
        ),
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

@Composable
fun ActionPickerScreen(
    onChooseApp: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: ActionPickerViewModel = hiltViewModel(),
) {
    val pick: (Action) -> Unit = { action ->
        if (action == Action.OpenApp) {
            onChooseApp()
        } else {
            viewModel.choose(action)
            onDone()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            PageTopBar(title = R.string.picker_title, onBack = onBack)
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            item {
                ActionRow(
                    title = Action.None.label,
                    summary = stringResource(Action.None.description),
                    icon = painterResource(Action.None.icon),
                    onClick = {
                        pick(Action.None)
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
                            pick(action)
                        },
                    )
                }
            }
        }
    }
}
