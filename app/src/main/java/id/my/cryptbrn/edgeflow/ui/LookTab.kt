package id.my.cryptbrn.edgeflow.ui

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.gesture.Zones
import id.my.cryptbrn.edgeflow.core.model.AnimationStyle
import id.my.cryptbrn.edgeflow.core.model.VibrationMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookTab(state: FluidState) {
    val settings = state.settings
    var picking by remember { mutableIntStateOf(PICK_NOTHING) }
    val hasShape = settings.animation != AnimationStyle.None && settings.animation != AnimationStyle.Icon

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
        ) {
            for (style in AnimationStyle.entries) {
                FilterChip(
                    selected = settings.animation == style,
                    onClick = {
                        state.updateSettings { current ->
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
                picking = PICK_PRIMARY
            },
        )
        ColorRow(
            title = R.string.accent_color_title,
            color = settings.accentColor,
            enabled = settings.animation != AnimationStyle.None,
            onClick = {
                picking = PICK_ACCENT
            },
        )
        SwitchRow(
            title = R.string.outline_title,
            summary = R.string.outline_summary,
            checked = settings.showOutline,
            enabled = hasShape,
            onCheckedChange = { on ->
                state.updateSettings { current ->
                    current.copy(showOutline = on)
                }
            },
        )

        SectionTitle(R.string.size_title)
        SliderRow(
            title = R.string.size_title,
            valueText = stringResource(R.string.percent_value, settings.scale),
            value = settings.scale.toFloat(),
            range = Zones.MIN_SCALE.toFloat()..Zones.MAX_SCALE.toFloat(),
            steps = SCALE_STEPS,
            onValueChange = { value ->
                val scale = (value / SCALE_STEP.toFloat()).toInt() * SCALE_STEP
                if (scale != settings.scale) {
                    state.updateSettings { current ->
                        current.copy(scale = scale)
                    }
                }
            },
        )

        SectionTitle(R.string.feedback_title)
        SwitchRow(
            title = R.string.sound_title,
            summary = R.string.sound_summary,
            checked = settings.sound,
            onCheckedChange = { on ->
                state.updateSettings { current ->
                    current.copy(sound = on)
                }
            },
        )
        Text(
            stringResource(R.string.vibration_title),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        FlowRow(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (mode in VibrationMode.entries) {
                FilterChip(
                    selected = settings.vibration == mode,
                    onClick = {
                        state.updateSettings { current ->
                            current.copy(vibration = mode)
                        }
                    },
                    label = { Text(stringResource(mode.label)) },
                )
            }
        }

        SectionTitle(R.string.try_title)
        SectionIntro(R.string.try_hint)
        TryBox(state, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(24.dp))
    }

    if (picking != PICK_NOTHING) {
        var current = settings.accentColor
        if (picking == PICK_PRIMARY) {
            current = settings.primaryColor
        }
        val slot = picking
        ColorPickerDialog(
            color = current,
            onPick = { color ->
                saveColor(state, slot, color)
                picking = PICK_NOTHING
            },
            onDismiss = {
                picking = PICK_NOTHING
            },
        )
    }
}

private fun saveColor(state: FluidState, slot: Int, color: Int) {
    state.updateSettings { current ->
        var next = current
        if (slot == PICK_PRIMARY) {
            next = current.copy(primaryColor = color)
        } else {
            next = current.copy(accentColor = color)
        }
        next
    }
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

private const val PICK_NOTHING = 0
private const val PICK_PRIMARY = 1
private const val PICK_ACCENT = 2
private const val DISABLED_ALPHA = 0.38f
private const val SCALE_STEP = 10
private const val SCALE_STEPS = 9
private val TRY_HEIGHT = 240.dp
