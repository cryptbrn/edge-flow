package id.my.cryptbrn.edgeflow.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.gesture.Zones
import id.my.cryptbrn.edgeflow.domain.model.AnimationStyle
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.VibrationMode
import id.my.cryptbrn.edgeflow.ui.components.SectionIntro
import id.my.cryptbrn.edgeflow.ui.components.SectionTitle
import id.my.cryptbrn.edgeflow.ui.components.SliderRow
import id.my.cryptbrn.edgeflow.ui.components.SwitchRow

private enum class ColorSlot {
    None,
    Primary,
    Accent,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookScreen(viewModel: LookViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    if (uiState.loading) {
        return
    }
    val settings = uiState.settings
    var picking by rememberSaveable {
        mutableStateOf(ColorSlot.None)
    }
    val hasShape =
        settings.animation != AnimationStyle.None && settings.animation != AnimationStyle.Icon

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        SectionTitle(R.string.animation_title, Modifier.padding(top = 8.dp, bottom = 0.dp))
        SectionIntro(R.string.animation_intro)
        FlowRow(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 3,
        ) {
            for (style in AnimationStyle.entries) {
                FilterChip(
                    selected = settings.animation == style,
                    onClick = {
                        viewModel.onSettingsChange { current ->
                            current.copy(animation = style)
                        }
                    },
                    label = { Text(stringResource(style.label)) },
                )
            }
        }

        SectionTitle(R.string.colors_title)
        ColorRow(
            title = R.string.primary_color_title,
            color = settings.primaryColor,
            enabled = hasShape,
            onClick = {
                picking = ColorSlot.Primary
            },
        )
        ColorRow(
            title = R.string.accent_color_title,
            color = settings.accentColor,
            enabled = settings.animation != AnimationStyle.None,
            onClick = {
                picking = ColorSlot.Accent
            },
        )
        SwitchRow(
            title = R.string.outline_title,
            summary = R.string.outline_summary,
            checked = settings.showOutline,
            enabled = hasShape,
            onCheckedChange = { on ->
                viewModel.onSettingsChange { current ->
                    current.copy(showOutline = on)
                }
            },
        )

        SliderRow(
            title = R.string.size_title,
            value = settings.scale,
            valueRange = Zones.MIN_SCALE..Zones.MAX_SCALE,
            steps = SCALE_STEPS,
            valueText = { scale ->
                stringResource(R.string.percent_value, scale)
            },
            onValueChange = { scale ->
                viewModel.onSettingsChange { current ->
                    current.copy(scale = scale)
                }
            },
        )

        SectionTitle(R.string.feedback_title)
        SwitchRow(
            title = R.string.sound_title,
            summary = R.string.sound_summary,
            checked = settings.sound,
            onCheckedChange = { on ->
                viewModel.onSettingsChange { current ->
                    current.copy(sound = on)
                }
            },
        )
        Text(
            stringResource(R.string.vibration_title),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            stringResource(R.string.vibration_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (mode in VibrationMode.entries) {
                FilterChip(
                    selected = settings.vibration == mode,
                    onClick = {
                        viewModel.onSettingsChange { current ->
                            current.copy(vibration = mode)
                        }
                    },
                    label = { Text(stringResource(mode.label)) },
                )
            }
        }

        SectionTitle(R.string.try_title)
        SectionIntro(R.string.try_hint)
        TryBox(
            settings = settings,
            trigger = uiState.trigger,
            icons = viewModel.actionIcons,
            modifier = Modifier.padding(top = 8.dp),
        )
        Spacer(Modifier.height(24.dp))
    }

    if (picking != ColorSlot.None) {
        var current = settings.accentColor
        if (picking == ColorSlot.Primary) {
            current = settings.primaryColor
        }
        val slot = picking
        ColorPickerDialog(
            color = current,
            onPick = { color ->
                viewModel.onSettingsChange { stored ->
                    stored.withColor(slot, color)
                }
                picking = ColorSlot.None
            },
            onDismiss = {
                picking = ColorSlot.None
            },
        )
    }
}

private fun AppSettings.withColor(slot: ColorSlot, color: Int): AppSettings {
    if (slot == ColorSlot.Primary) {
        return copy(primaryColor = color)
    }
    return copy(accentColor = color)
}

@Composable
private fun ColorRow(title: Int, color: Int, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var tint = scheme.onSurface
    if (!enabled) {
        tint = scheme.onSurface.copy(alpha = DISABLED_ALPHA)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color(color))
                .border(1.dp, scheme.outline, CircleShape),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            stringResource(title),
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
        )
    }
}

private const val DISABLED_ALPHA = 0.38f
private const val SCALE_STEPS = 9
