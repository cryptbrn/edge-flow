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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R

private class Channel(val label: Int, val shift: Int, val tint: Color)

private val channels = listOf(
    Channel(R.string.color_red, 16, Color.Red),
    Channel(R.string.color_green, 8, Color.Green),
    Channel(R.string.color_blue, 0, Color.Blue),
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun ColorPickerDialog(color: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    var custom by remember { mutableStateOf(color !in PRESETS) }
    var mixed by remember { mutableIntStateOf(color) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            if (custom) {
                TextButton(
                    onClick = {
                        onPick(mixed)
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (preset in PRESETS) {
                        Swatch(
                            color = preset,
                            selected = preset == color,
                            onPick = onPick,
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(value = custom, role = Role.Switch, onValueChange = { on ->
                            custom = on
                        }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.color_custom),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = custom, onCheckedChange = null)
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
                    for (channel in channels) {
                        ChannelSlider(
                            channel = channel,
                            mixed = mixed,
                            onLevel = { level ->
                                val mask = CHANNEL_MASK shl channel.shift
                                mixed = (mixed and mask.inv()) or (level shl channel.shift)
                            },
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun Swatch(color: Int, selected: Boolean, onPick: (Int) -> Unit) {
    var ring: Modifier = Modifier
    if (selected) {
        ring = Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
    }
    Box(
        modifier = Modifier
            .size(SWATCH_SIZE)
            .clip(CircleShape)
            .background(Color(color))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable {
                onPick(color)
            }.then(ring),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelSlider(channel: Channel, mixed: Int, onLevel: (Int) -> Unit) {
    val level = (mixed ushr channel.shift) and CHANNEL_MASK
    Text(stringResource(channel.label), style = MaterialTheme.typography.bodySmall)
    Slider(
        value = level.toFloat(),
        onValueChange = { value ->
            onLevel(value.toInt().coerceIn(0, CHANNEL_MASK))
        },
        valueRange = 0f..255f,
        thumb = {
            Box(Modifier.size(THUMB_SIZE).clip(CircleShape).background(channel.tint))
        },
    )
}

private val PRESETS: List<Int> = longArrayOf(
    0xFF000000,
    0xFFFFFFFF,
    0xFF444444,
    0xFF888888,
    0xFFCCCCCC,
    0xFFF44336,
    0xFFE91E63,
    0xFF9C27B0,
    0xFF673AB7,
    0xFF3F51B5,
    0xFF2196F3,
    0xFF03A9F4,
    0xFF00BCD4,
    0xFF009688,
    0xFF4CAF50,
    0xFF8BC34A,
    0xFFCDDC39,
    0xFFFFC107,
    0xFFFF9800,
    0xFFFF5722,
    0xFF795548,
    0xFF607D8B,
).map { argb ->
    argb.toInt()
}

private const val CHANNEL_MASK = 0xFF
private val SWATCH_SIZE = 42.dp
private val THUMB_SIZE = 20.dp
