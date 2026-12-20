package id.my.cryptbrn.edgeflow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.Action
import id.my.cryptbrn.edgeflow.core.ActionSpec
import id.my.cryptbrn.edgeflow.core.Edge
import id.my.cryptbrn.edgeflow.core.Slot
import id.my.cryptbrn.edgeflow.core.ServiceStatus
import id.my.cryptbrn.edgeflow.core.TriggerConfig
import id.my.cryptbrn.edgeflow.core.withAction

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

    val edge = Edge.entries.firstOrNull { it.name == edgeName } ?: Edge.Bottom
    val slot = Slot.entries.firstOrNull { it.name == slotName } ?: Slot.Quick

    fun choose(action: Action, data: String) {
        val trigger = state.triggers[edge]
        if (trigger != null) {
            state.save(trigger.withAction(zone, slot, ActionSpec(action, data)))
        }
        page = Page.Trigger
    }

    BackHandler(enabled = page != Page.Tabs) {
        if (page == Page.AppPicker) {
            page = Page.Picker
        } else {
            page = Page.Tabs
        }
    }

    if (page == Page.Trigger) {
        TriggerScreen(
            state = state,
            edge = edge,
            onBack = { page = Page.Tabs },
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
            onBack = { page = Page.Trigger },
            onPick = { action ->
                if (action == Action.OpenApp) {
                    page = Page.AppPicker
                } else {
                    choose(action, "")
                }
            },
        )
        return
    }
    if (page == Page.AppPicker) {
        AppPickerScreen(
            state = state,
            onBack = { page = Page.Picker },
            onPick = { pkg -> choose(Action.OpenApp, pkg) },
        )
        return
    }
    if (page == Page.About) {
        AboutScreen(serviceEnabled = state.serviceEnabled, onBack = { page = Page.Tabs })
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = { page = Page.About }) {
                        Icon(
                            painterResource(R.drawable.ic_info),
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
                        onClick = { tab = item },
                        icon = {
                            Icon(painterResource(item.icon), contentDescription = null)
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

@Composable
private fun GesturesTab(state: FluidState, onOpenEdge: (Edge) -> Unit) {
    val context = LocalContext.current
    val settings = state.settings
    val serviceOn = state.serviceEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (!serviceOn) {
            ServiceCard(onOpen = { context.openSettings(ServiceStatus.settingsIntent(context)) })
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.master_title),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(16.dp))
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { on -> state.updateSettings { it.copy(enabled = on) } },
                        enabled = serviceOn,
                    )
                }
                Spacer(Modifier.padding(2.dp))
                var hint = R.string.master_hint_off
                if (!serviceOn) {
                    hint = R.string.service_running_off
                } else if (settings.enabled) {
                    hint = R.string.master_hint_on
                }
                Text(
                    stringResource(hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionTitle(R.string.edges_title)
        SectionIntro(R.string.edges_intro)
        for (edge in Edge.entries) {
            val trigger = state.triggers[edge]
            if (trigger == null) {
                continue
            }
            EdgeRow(state, edge, trigger, active = serviceOn && settings.enabled, onOpenEdge = onOpenEdge)
        }

        SectionTitle(R.string.hold_duration_title)
        SectionIntro(R.string.hold_duration_intro)
        SliderRow(
            title = R.string.hold_duration_title,
            valueText = stringResource(R.string.millis, settings.holdDurationMs),
            value = settings.holdDurationMs.toFloat(),
            range = 100f..600f,
            steps = 9,
            onValueChange = { value ->
                val ms = (value / 50f).toInt() * 50
                if (ms != settings.holdDurationMs) {
                    state.updateSettings { it.copy(holdDurationMs = ms) }
                }
            },
        )
    }
}

@Composable
private fun ServiceCard(onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(
                stringResource(R.string.service_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.padding(3.dp))
            Text(stringResource(R.string.service_body), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.padding(6.dp))
            Button(onClick = onOpen) {
                Text(stringResource(R.string.service_action))
            }
        }
    }
}

@Composable
private fun EdgeRow(
    state: FluidState,
    edge: Edge,
    trigger: TriggerConfig,
    active: Boolean,
    onOpenEdge: (Edge) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onOpenEdge(edge) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EdgeGlyph(edge, active = active && trigger.enabled)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(edge.label), style = MaterialTheme.typography.bodyLarge)
            Text(
                edgeSummary(edge, trigger, state::appLabel),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = trigger.enabled,
            onCheckedChange = { on -> state.save(trigger.copy(enabled = on)) },
        )
    }
}

@Composable
private fun edgeSummary(edge: Edge, trigger: TriggerConfig, appLabel: (String) -> String): String {
    if (!trigger.hasAction()) {
        return stringResource(R.string.edge_no_actions)
    }
    val parts = ArrayList<String>()
    for (segment in trigger.segments) {
        var text = actionName(segment.quick, appLabel)
        if (segment.hold.isSet()) {
            text = stringResource(R.string.zone_summary_hold, text, actionName(segment.hold, appLabel))
        }
        parts.add(text)
    }
    val lines = ArrayList<String>()
    if (trigger.segments.size > 1) {
        lines.add(pluralStringResource(R.plurals.zones_count, trigger.segments.size, trigger.segments.size))
    }
    lines.add(parts.joinToString(" · "))
    if (trigger.swipeStart.isSet()) {
        lines.add(stringResource(edge.alongStart) + ": " + actionName(trigger.swipeStart, appLabel))
    }
    if (trigger.swipeEnd.isSet()) {
        lines.add(stringResource(edge.alongEnd) + ": " + actionName(trigger.swipeEnd, appLabel))
    }
    return lines.joinToString("\n")
}
