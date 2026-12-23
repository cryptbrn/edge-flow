package id.my.cryptbrn.edgeflow.ui.gestures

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import id.my.cryptbrn.edgeflow.ui.backup.BackupSection
import id.my.cryptbrn.edgeflow.ui.components.SectionIntro
import id.my.cryptbrn.edgeflow.ui.components.SectionTitle
import id.my.cryptbrn.edgeflow.ui.components.SliderRow
import id.my.cryptbrn.edgeflow.ui.components.actionName
import id.my.cryptbrn.edgeflow.ui.components.openSettings

@Composable
fun GesturesScreen(onOpenEdge: (Edge) -> Unit, viewModel: GesturesViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    if (uiState.loading) {
        return
    }
    val settings = uiState.settings
    val active = uiState.serviceEnabled && settings.enabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (!uiState.serviceEnabled) {
            ServiceCard(
                onOpen = {
                    context.openSettings(viewModel.serviceSettingsIntents())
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
                        onCheckedChange = viewModel::onGesturesEnabledChange,
                        enabled = uiState.serviceEnabled,
                    )
                }
                Spacer(Modifier.padding(2.dp))
                Text(
                    stringResource(masterHint(uiState.serviceEnabled, settings.enabled)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionTitle(R.string.edges_title)
        SectionIntro(R.string.edges_intro)
        for (trigger in uiState.triggers) {
            EdgeRow(
                trigger = trigger,
                active = active,
                apps = uiState.apps,
                onOpen = onOpenEdge,
                onEnabledChange = { on ->
                    viewModel.onTriggerEnabledChange(trigger.edge, on)
                },
            )
        }

        SliderRow(
            title = R.string.hold_duration_title,
            value = settings.holdDurationMs,
            valueRange = HOLD_RANGE,
            steps = HOLD_STEPS,
            intro = R.string.hold_duration_intro,
            valueText = { ms ->
                stringResource(R.string.millis, ms)
            },
            onValueChange = viewModel::onHoldDurationChange,
        )

        BackupSection()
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
    trigger: TriggerConfig,
    active: Boolean,
    apps: List<InstalledApp>,
    onOpen: (Edge) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
) {
    val edge = trigger.edge
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) {
                onOpen(edge)
            }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EdgeGlyph(edge, active = active && trigger.enabled)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(edge.label), style = MaterialTheme.typography.bodyLarge)
            Text(
                edgeSummary(trigger, apps),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = trigger.enabled, onCheckedChange = onEnabledChange)
    }
}

@Composable
private fun edgeSummary(trigger: TriggerConfig, apps: List<InstalledApp>): String {
    if (!trigger.hasAction()) {
        return stringResource(R.string.edge_no_actions)
    }
    val zones = ArrayList<String>()
    for (segment in trigger.segments) {
        var text = actionName(segment.quick, apps)
        if (segment.hold.isSet()) {
            text = stringResource(R.string.zone_summary_hold, text, actionName(segment.hold, apps))
        }
        zones.add(text)
    }
    val lines = ArrayList<String>()
    if (trigger.segments.size > 1) {
        lines.add(
            pluralStringResource(
                R.plurals.zones_count,
                trigger.segments.size,
                trigger.segments.size,
            ),
        )
    }
    lines.add(zones.joinToString(SEPARATOR))
    if (trigger.swipeStart.isSet()) {
        lines.add(
            stringResource(trigger.edge.alongStart) + ": " + actionName(trigger.swipeStart, apps),
        )
    }
    if (trigger.swipeEnd.isSet()) {
        lines.add(stringResource(trigger.edge.alongEnd) + ": " + actionName(trigger.swipeEnd, apps))
    }
    return lines.joinToString("\n")
}

private const val SEPARATOR = " \u00b7 "
private val HOLD_RANGE = 100..600
private const val HOLD_STEPS = 9
