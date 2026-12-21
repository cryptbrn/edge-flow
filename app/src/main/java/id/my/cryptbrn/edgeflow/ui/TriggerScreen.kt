package id.my.cryptbrn.edgeflow.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.gesture.Zones
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.Slot
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig
import id.my.cryptbrn.edgeflow.core.model.withZoneCount

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriggerScreen(
    state: FluidState,
    edge: Edge,
    onBack: () -> Unit,
    onPick: (Int, Slot) -> Unit,
) {
    val trigger = state.triggers[edge]
    if (trigger == null) {
        return
    }
    var zone by rememberSaveable(edge.name) { mutableIntStateOf(0) }
    val count = trigger.segments.size
    val zoneIndex = zone.coerceIn(0, count - 1)
    val segment = trigger.segments[zoneIndex]

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(edge.label)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    Switch(
                        checked = trigger.enabled,
                        onCheckedChange = { on ->
                            state.save(trigger.copy(enabled = on))
                        },
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            TriggerPreview(edge, trigger, zoneIndex)

            SectionTitle(R.string.gestures_section)
            SliderRow(
                title = R.string.zones_title,
                valueText = pluralStringResource(R.plurals.zones_count, count, count),
                value = count.toFloat(),
                range = ZONE_RANGE,
                steps = ZONE_STEPS,
                intro = R.string.zones_intro,
                onValueChange = { value ->
                    val wanted = value.toInt()
                    if (wanted != count) {
                        zone = 0
                        state.save(trigger.withZoneCount(wanted))
                    }
                },
            )
            if (count > 1) {
                ZoneChips(count, zoneIndex, onPick = { picked ->
                    zone = picked
                })
            }
            SlotRow(
                state = state,
                title = R.string.quick_title,
                hint = R.string.quick_summary,
                spec = segment.quick,
                onClick = {
                    onPick(zoneIndex, Slot.Quick)
                },
            )
            SlotRow(
                state = state,
                title = R.string.hold_title,
                hint = R.string.hold_summary,
                spec = segment.hold,
                onClick = {
                    onPick(zoneIndex, Slot.Hold)
                },
            )

            SectionTitle(R.string.along_section)
            SectionIntro(R.string.along_intro)
            SlotRow(
                state = state,
                title = edge.alongStart,
                hint = edge.alongStartHint,
                spec = trigger.swipeStart,
                onClick = {
                    onPick(zoneIndex, Slot.SwipeStart)
                },
            )
            SlotRow(
                state = state,
                title = edge.alongEnd,
                hint = edge.alongEndHint,
                spec = trigger.swipeEnd,
                onClick = {
                    onPick(zoneIndex, Slot.SwipeEnd)
                },
            )

            SectionTitle(R.string.instant_title)
            SwitchRow(
                title = R.string.instant_primary,
                summary = R.string.instant_primary_summary,
                checked = trigger.instantPrimary,
                onCheckedChange = { on ->
                    state.save(trigger.copy(instantPrimary = on))
                },
            )
            SwitchRow(
                title = R.string.instant_secondary,
                summary = R.string.instant_secondary_summary,
                checked = trigger.instantSecondary,
                enabled = !trigger.instantPrimary,
                onCheckedChange = { on ->
                    state.save(trigger.copy(instantSecondary = on))
                },
            )

            SectionTitle(R.string.zone_section)
            if (edge == Edge.Bottom && !state.gestureNavigation) {
                SwitchRow(
                    title = R.string.cover_bar_title,
                    summary = R.string.cover_bar_summary,
                    checked = trigger.coverBar,
                    onCheckedChange = { on ->
                        state.save(trigger.copy(coverBar = on))
                    },
                )
            }
            SliderRow(
                title = R.string.location_title,
                valueText = locationHint(edge),
                value = trigger.location.toFloat(),
                range = PERCENT_RANGE,
                onValueChange = { value ->
                    val location = value.toInt()
                    if (location != trigger.location) {
                        state.save(trigger.copy(location = location))
                    }
                },
            )
            SliderRow(
                title = R.string.length_title,
                valueText = stringResource(R.string.percent_of_edge, trigger.size),
                value = trigger.size.toFloat(),
                range = Zones.MIN_SIZE.toFloat()..Zones.MAX_SIZE.toFloat(),
                intro = R.string.length_intro,
                onValueChange = { value ->
                    val size = value.toInt()
                    if (size != trigger.size) {
                        state.save(trigger.copy(size = size))
                    }
                },
            )
            SliderRow(
                title = R.string.thickness_title,
                valueText = stringResource(R.string.dp_value, trigger.thickness),
                value = trigger.thickness.toFloat(),
                range = Zones.MIN_THICKNESS.toFloat()..Zones.MAX_THICKNESS.toFloat(),
                intro = R.string.thickness_intro,
                onValueChange = { value ->
                    val thickness = value.toInt()
                    if (thickness != trigger.thickness) {
                        state.save(trigger.copy(thickness = thickness))
                    }
                },
            )
            SliderRow(
                title = R.string.visibility_title,
                valueText = stringResource(R.string.percent_value, trigger.opacity),
                value = trigger.opacity.toFloat(),
                range = PERCENT_RANGE,
                intro = R.string.visibility_intro,
                onValueChange = { value ->
                    val opacity = value.toInt()
                    if (opacity != trigger.opacity) {
                        state.save(trigger.copy(opacity = opacity))
                    }
                },
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun locationHint(edge: Edge): String {
    if (edge.isHorizontal()) {
        return stringResource(R.string.location_horizontal)
    }
    return stringResource(R.string.location_vertical)
}

@Composable
private fun ZoneChips(count: Int, selected: Int, onPick: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (index in 0 until count) {
            FilterChip(
                selected = index == selected,
                onClick = {
                    onPick(index)
                },
                label = { Text(stringResource(R.string.zones_count, index + 1)) },
            )
        }
    }
}

@Composable
private fun SlotRow(
    state: FluidState,
    title: Int,
    hint: Int,
    spec: ActionSpec,
    onClick: () -> Unit,
) {
    var summary = stringResource(hint)
    if (spec.isSet()) {
        summary = actionName(spec, state::appLabel)
    }
    val icon = actionPainter(
        spec = spec,
        appIcon = { pkg ->
            appPainterOf(state.apps, pkg)
        },
    )
    ActionRow(
        title = title,
        summary = summary,
        icon = icon,
        onClick = onClick,
    )
}

@Composable
private fun TriggerPreview(edge: Edge, trigger: TriggerConfig, selected: Int) {
    val outline = MaterialTheme.colorScheme.outline
    val soft = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    val strong = MaterialTheme.colorScheme.primary
    val background = MaterialTheme.colorScheme.surfaceVariant

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(PREVIEW_HEIGHT)
            .clip(RoundedCornerShape(20.dp))
            .background(background),
    ) {
        val margin = 16.dp.toPx()
        val bodyHeight = size.height - margin * 2
        val bodyWidth = bodyHeight * 9f / 19.5f
        val left = (size.width - bodyWidth) / 2f
        val top = margin
        drawRoundRect(
            color = outline,
            topLeft = Offset(left, top),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(2.dp.toPx()),
        )

        var span = bodyHeight
        var spanStart = top
        if (edge.isHorizontal()) {
            span = bodyWidth
            spanStart = left
        }
        val length = span * Zones.lengthShare(trigger.size)
        val start = spanStart + Zones.startOffset(span.toInt(), length.toInt(), trigger.location)
        val count = trigger.segments.size
        val zoneLength = length / count
        val pull = (Zones.thicknessDp(trigger.thickness) - Zones.MIN_THICKNESS) /
            (Zones.MAX_THICKNESS - Zones.MIN_THICKNESS)
        val depth = 3.dp.toPx() + pull * 8.dp.toPx()
        val gap = 1.dp.toPx()

        for (index in 0 until count) {
            var color = soft
            if (index == selected) {
                color = strong
            }
            val from = start + index * zoneLength + gap
            val to = start + (index + 1) * zoneLength - gap
            if (edge == Edge.Bottom) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(from, top + bodyHeight - depth),
                    size = Size(to - from, depth),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
            if (edge == Edge.Top) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(from, top),
                    size = Size(to - from, depth),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
            if (edge == Edge.Left) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, from),
                    size = Size(depth, to - from),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
            if (edge == Edge.Right) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left + bodyWidth - depth, from),
                    size = Size(depth, to - from),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
        }
    }
}

private val PERCENT_RANGE = 0f..100f
private val ZONE_RANGE = 1f..TriggerConfig.MAX_SEGMENTS.toFloat()
private const val ZONE_STEPS = TriggerConfig.MAX_SEGMENTS - 2
private val PREVIEW_HEIGHT = 220.dp
