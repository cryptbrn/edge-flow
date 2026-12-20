package id.my.cryptbrn.edgeflow.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig
import id.my.cryptbrn.edgeflow.core.service.ServiceStatus

@Composable
fun GesturesTab(state: FluidState, onOpenEdge: (Edge) -> Unit) {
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
            ServiceCard(
                onOpen = {
                    context.openSettings(ServiceStatus.settingsIntent(context))
                },
            )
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
                        onCheckedChange = { on ->
                            state.updateSettings { current ->
                                current.copy(enabled = on)
                            }
                        },
                        enabled = serviceOn,
                    )
                }
                Spacer(Modifier.padding(2.dp))
                Text(
                    stringResource(masterHint(serviceOn, settings.enabled)),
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
            EdgeRow(
                state = state,
                edge = edge,
                trigger = trigger,
                active = serviceOn && settings.enabled,
                onOpenEdge = onOpenEdge,
            )
        }

        SectionTitle(R.string.hold_duration_title)
        SectionIntro(R.string.hold_duration_intro)
        SliderRow(
            title = R.string.hold_duration_title,
            valueText = stringResource(R.string.millis, settings.holdDurationMs),
            value = settings.holdDurationMs.toFloat(),
            range = HOLD_RANGE,
            steps = HOLD_STEPS,
            onValueChange = { value ->
                val ms = (value / HOLD_STEP.toFloat()).toInt() * HOLD_STEP
                if (ms != settings.holdDurationMs) {
                    state.updateSettings { current ->
                        current.copy(holdDurationMs = ms)
                    }
                }
            },
        )
    }
}

private fun masterHint(serviceOn: Boolean, enabled: Boolean): Int {
    if (!serviceOn) {
        return R.string.service_running_off
    }
    if (enabled) {
        return R.string.master_hint_on
    }
    return R.string.master_hint_off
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
            .clickable(role = Role.Button) {
                onOpenEdge(edge)
            }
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
            onCheckedChange = { on ->
                state.save(trigger.copy(enabled = on))
            },
        )
    }
}

@Composable
private fun edgeSummary(edge: Edge, trigger: TriggerConfig, appLabel: (String) -> String): String {
    if (!trigger.hasAction()) {
        return stringResource(R.string.edge_no_actions)
    }
    val zones = ArrayList<String>()
    for (segment in trigger.segments) {
        var text = actionName(segment.quick, appLabel)
        if (segment.hold.isSet()) {
            text = stringResource(R.string.zone_summary_hold, text, actionName(segment.hold, appLabel))
        }
        zones.add(text)
    }
    val lines = ArrayList<String>()
    if (trigger.segments.size > 1) {
        lines.add(pluralStringResource(R.plurals.zones_count, trigger.segments.size, trigger.segments.size))
    }
    lines.add(zones.joinToString(SEPARATOR))
    if (trigger.swipeStart.isSet()) {
        lines.add(stringResource(edge.alongStart) + ": " + actionName(trigger.swipeStart, appLabel))
    }
    if (trigger.swipeEnd.isSet()) {
        lines.add(stringResource(edge.alongEnd) + ": " + actionName(trigger.swipeEnd, appLabel))
    }
    return lines.joinToString("\n")
}

private const val SEPARATOR = " \u00b7 "
private val HOLD_RANGE = 100f..600f
private const val HOLD_STEP = 50
private const val HOLD_STEPS = 9
