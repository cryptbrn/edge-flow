package id.my.cryptbrn.edgeflow.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun SliderRow(
    title: Int,
    value: Int,
    valueRange: ClosedRange<Int>,
    valueText: @Composable (Int) -> String,
    onValueChange: (Int) -> Unit,
    steps: Int = 0,
    intro: Int? = null,
) {
    var dragging by remember { mutableStateOf(false) }
    var draggedTo by remember { mutableFloatStateOf(value.toFloat()) }
    var letGoAt by remember { mutableStateOf<Float?>(null) }

    var shown = value.toFloat()
    if (dragging) {
        shown = draggedTo
    } else {
        val waiting = letGoAt
        if (waiting != null && waiting != shown) {
            shown = waiting
        }
    }
    LaunchedEffect(value) {
        if (letGoAt == value.toFloat()) {
            letGoAt = null
        }
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                valueText(shown.roundToInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (intro != null) {
            Text(
                stringResource(intro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = shown,
            onValueChange = { moved ->
                dragging = true
                draggedTo = moved
            },
            onValueChangeFinished = {
                dragging = false
                letGoAt = draggedTo
                onValueChange(draggedTo.roundToInt())
            },
            valueRange = valueRange.start.toFloat()..valueRange.endInclusive.toFloat(),
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
