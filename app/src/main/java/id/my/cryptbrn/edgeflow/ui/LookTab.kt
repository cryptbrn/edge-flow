package id.my.cryptbrn.edgeflow.ui

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.Action
import id.my.cryptbrn.edgeflow.core.ActionSpec
import id.my.cryptbrn.edgeflow.core.AnimationStyle
import id.my.cryptbrn.edgeflow.core.Defaults
import id.my.cryptbrn.edgeflow.core.Edge
import id.my.cryptbrn.edgeflow.core.FeedbackView
import id.my.cryptbrn.edgeflow.core.VibrationMode
import id.my.cryptbrn.edgeflow.core.Zones

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookTab(state: FluidState) {
    val settings = state.settings
    var picking by remember { mutableIntStateOf(0) }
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
                    onClick = { state.updateSettings { it.copy(animation = style) } },
                    label = { Text(stringResource(style.label)) },
                )
            }
        }

        SectionTitle(R.string.colors_title)
        ColorRow(R.string.primary_color_title, settings.primaryColor, hasShape) { picking = 1 }
        ColorRow(
            R.string.accent_color_title,
            settings.accentColor,
            settings.animation != AnimationStyle.None,
        ) { picking = 2 }
        SwitchRow(
            title = R.string.outline_title,
            summary = R.string.outline_summary,
            checked = settings.showOutline,
            enabled = hasShape,
            onCheckedChange = { on -> state.updateSettings { it.copy(showOutline = on) } },
        )

        SectionTitle(R.string.size_title)
        SliderRow(
            title = R.string.size_title,
            valueText = stringResource(R.string.percent_value, settings.scale),
            value = settings.scale.toFloat(),
            range = Zones.MIN_SCALE.toFloat()..Zones.MAX_SCALE.toFloat(),
            steps = 9,
            onValueChange = { value ->
                val scale = (value / 10f).toInt() * 10
                if (scale != settings.scale) {
                    state.updateSettings { it.copy(scale = scale) }
                }
            },
        )

        SectionTitle(R.string.feedback_title)
        SwitchRow(
            title = R.string.sound_title,
            summary = R.string.sound_summary,
            checked = settings.sound,
            onCheckedChange = { on -> state.updateSettings { it.copy(sound = on) } },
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
                    onClick = { state.updateSettings { it.copy(vibration = mode) } },
                    label = { Text(stringResource(mode.label)) },
                )
            }
        }

        SectionTitle(R.string.try_title)
        SectionIntro(R.string.try_hint)
        TryBox(state, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(24.dp))
    }

    if (picking != 0) {
        var current = settings.accentColor
        if (picking == 1) {
            current = settings.primaryColor
        }
        val slot = picking
        ColorPickerDialog(
            color = current,
            onPick = { color ->
                state.updateSettings { currentSettings ->
                    if (slot == 1) {
                        return@updateSettings currentSettings.copy(primaryColor = color)
                    }
                    return@updateSettings currentSettings.copy(accentColor = color)
                }
                picking = 0
            },
            onDismiss = { picking = 0 },
        )
    }
}

@Composable
private fun ColorRow(title: Int, color: Int, enabled: Boolean, onClick: () -> Unit) {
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
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
        Spacer(Modifier.width(16.dp))
        var tint = MaterialTheme.colorScheme.onSurface
        if (!enabled) {
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        }
        Text(
            stringResource(title),
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ColorPickerDialog(color: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var custom by remember { mutableStateOf(color !in PRESETS) }
    var mixed by remember { mutableIntStateOf(color) }
    val channels = listOf(
        Triple(R.string.color_red, 16, Color.Red),
        Triple(R.string.color_green, 8, Color.Green),
        Triple(R.string.color_blue, 0, Color.Blue),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            if (custom) {
                TextButton(onClick = { onPick(mixed) }) {
                    Text(stringResource(R.string.ok))
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (preset in PRESETS) {
                        var border: Modifier = Modifier
                        if (preset == color) {
                            border = Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(preset))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clickable { onPick(preset) }
                                .then(border),
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.color_custom),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = custom,
                        onCheckedChange = { custom = it },
                    )
                }
                if (custom) {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 8.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(mixed))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                    for ((label, shift, tint) in channels) {
                        val level = (mixed ushr shift) and 0xFF
                        Text(stringResource(label), style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = level.toFloat(),
                            onValueChange = { value ->
                                val next = value.toInt().coerceIn(0, 255)
                                val mask = 0xFF shl shift
                                mixed = (mixed and mask.inv()) or (next shl shift)
                            },
                            valueRange = 0f..255f,
                            thumb = { Box(Modifier.size(20.dp).clip(CircleShape).background(tint)) },
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun TryBox(state: FluidState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings = state.settings
    val trigger = state.triggers[Edge.Bottom] ?: Defaults.trigger(Edge.Bottom)
    val segment = trigger.segments.firstOrNull()

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp)),
        factory = { created -> FeedbackView(created) },
        update = { view ->
            view.configure(settings)
            view.startPreview(
                trigger,
                previewIcon(context, state, segment?.quick, settings.accentColor),
                previewIcon(context, state, segment?.hold, settings.accentColor),
                settings.holdDurationMs.toLong(),
            )
        },
    )
}

private fun previewIcon(context: Context, state: FluidState, spec: ActionSpec?, tint: Int): Drawable? {
    if (spec == null || !spec.isSet()) {
        return null
    }
    if (spec.action == Action.OpenApp) {
        for (app in state.apps) {
            val icon = app.icon
            if (app.packageName == spec.data && icon != null) {
                return BitmapDrawable(context.resources, icon)
            }
        }
        return null
    }
    return context.getDrawable(spec.action.icon)?.mutate()?.apply { setTint(tint) }
}

private val PRESETS = listOf(
    0xFF000000, 0xFFFFFFFF, 0xFF444444, 0xFF888888, 0xFFCCCCCC,
    0xFFF44336, 0xFFE91E63, 0xFF9C27B0, 0xFF673AB7, 0xFF3F51B5,
    0xFF2196F3, 0xFF03A9F4, 0xFF00BCD4, 0xFF009688, 0xFF4CAF50,
    0xFF8BC34A, 0xFFCDDC39, 0xFFFFC107, 0xFFFF9800, 0xFFFF5722,
    0xFF795548, 0xFF607D8B,
).map { it.toInt() }
