package id.my.cryptbrn.edgeflow.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.AppRuleMode
import id.my.cryptbrn.edgeflow.core.InstalledApp

@Composable
fun AppsTab(state: FluidState) {
    val settings = state.settings
    var query by rememberSaveable { mutableStateOf("") }
    val listing = settings.appRuleMode != AppRuleMode.Everywhere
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
                onCheckedChange = { on -> state.updateSettings { it.copy(pauseOnLockScreen = on) } },
            )
        }
        item {
            SwitchRow(
                title = R.string.pause_immersive,
                summary = R.string.pause_immersive_summary,
                checked = settings.pauseInImmersiveMode,
                onCheckedChange = { on -> state.updateSettings { it.copy(pauseInImmersiveMode = on) } },
            )
        }
        item {
            SwitchRow(
                title = R.string.pause_keyboard,
                summary = null,
                checked = settings.pauseWithKeyboard,
                onCheckedChange = { on -> state.updateSettings { it.copy(pauseWithKeyboard = on) } },
            )
        }
        item {
            SectionTitle(R.string.per_app_section)
            SectionIntro(R.string.per_app_intro)
            val modes = AppRuleMode.entries
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            ) {
                for ((index, mode) in modes.withIndex()) {
                    SegmentedButton(
                        selected = settings.appRuleMode == mode,
                        onClick = { state.updateSettings { it.copy(appRuleMode = mode) } },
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
        if (listing) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    placeholder = { Text(stringResource(R.string.search_apps)) },
                    singleLine = true,
                )
            }
            if (state.appsLoading) {
                item {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            }
            if (!state.appsLoading && filtered.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.apps_empty_list),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
            items(filtered, key = { it.packageName }) { app ->
                val ticked = app.packageName in settings.listedApps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = ticked,
                            role = Role.Checkbox,
                            onValueChange = { on ->
                                state.updateSettings { current ->
                                    val next = current.listedApps.toMutableSet()
                                    if (on) {
                                        next.add(app.packageName)
                                    } else {
                                        next.remove(app.packageName)
                                    }
                                    current.copy(listedApps = next)
                                }
                            },
                        )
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
        }
    }
}
