package id.my.cryptbrn.edgeflow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.Slot
import id.my.cryptbrn.edgeflow.core.model.withAction

private enum class Page {
    Tabs,
    Trigger,
    Picker,
    AppPicker,
    About,
}

private enum class Tab(val label: Int, val icon: Int) {
    Gestures(R.string.tab_gestures, R.drawable.ic_action_toggle),
    Apps(R.string.tab_apps, R.drawable.ic_action_app),
    Look(R.string.tab_look, R.drawable.ic_look),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EdgeFlowApp(state: FluidState) {
    var page by rememberSaveable { mutableStateOf(Page.Tabs) }
    var tab by rememberSaveable { mutableStateOf(Tab.Gestures) }
    var edgeName by rememberSaveable { mutableStateOf(Edge.Bottom.name) }
    var zone by rememberSaveable { mutableIntStateOf(0) }
    var slotName by rememberSaveable { mutableStateOf(Slot.Quick.name) }
    val edge = edgeNamed(edgeName)
    val slot = slotNamed(slotName)

    BackHandler(enabled = page != Page.Tabs) {
        page = parentOf(page)
    }

    if (page == Page.Trigger) {
        TriggerScreen(
            state = state,
            edge = edge,
            onBack = {
                page = Page.Tabs
            },
            onPick = { zoneIndex, picked ->
                zone = zoneIndex
                slotName = picked.name
                page = Page.Picker
            },
        )
        return
    }
    if (page == Page.Picker) {
        PickerScreen(
            onBack = {
                page = Page.Trigger
            },
            onPick = { action ->
                if (action == Action.OpenApp) {
                    page = Page.AppPicker
                } else {
                    chooseAction(state, edge, zone, slot, action, "")
                    page = Page.Trigger
                }
            },
        )
        return
    }
    if (page == Page.AppPicker) {
        AppPickerScreen(
            state = state,
            onBack = {
                page = Page.Picker
            },
            onPick = { pkg ->
                chooseAction(state, edge, zone, slot, Action.OpenApp, pkg)
                page = Page.Trigger
            },
        )
        return
    }
    if (page == Page.About) {
        AboutScreen(
            serviceEnabled = state.serviceEnabled,
            onBack = {
                page = Page.Tabs
            },
        )
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = {
                        page = Page.About
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = stringResource(R.string.about_title),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                for (item in Tab.entries) {
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = {
                            tab = item
                        },
                        icon = {
                            Icon(painter = painterResource(item.icon), contentDescription = null)
                        },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (tab == Tab.Gestures) {
                GesturesTab(
                    state = state,
                    onOpenEdge = { picked ->
                        edgeName = picked.name
                        zone = 0
                        page = Page.Trigger
                    },
                )
            }
            if (tab == Tab.Apps) {
                AppsTab(state)
            }
            if (tab == Tab.Look) {
                LookTab(state)
            }
        }
    }
}

private fun chooseAction(
    state: FluidState,
    edge: Edge,
    zone: Int,
    slot: Slot,
    action: Action,
    data: String,
) {
    val trigger = state.triggers[edge]
    if (trigger == null) {
        return
    }
    state.save(trigger.withAction(zone, slot, ActionSpec(action, data)))
}

private fun parentOf(page: Page): Page {
    if (page == Page.AppPicker) {
        return Page.Picker
    }
    return Page.Tabs
}

private fun edgeNamed(name: String): Edge {
    for (edge in Edge.entries) {
        if (edge.name == name) {
            return edge
        }
    }
    return Edge.Bottom
}

private fun slotNamed(name: String): Slot {
    for (slot in Slot.entries) {
        if (slot.name == name) {
            return slot
        }
    }
    return Slot.Quick
}
