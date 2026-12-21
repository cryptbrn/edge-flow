package id.my.cryptbrn.edgeflow.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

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
    var dragged by remember { mutableIntStateOf(value) }
    var shown = value
    if (dragging) {
        shown = dragged
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                valueText(shown),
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
            value = shown.toFloat(),
            onValueChange = { moved ->
                dragging = true
                dragged = moved.toInt()
            },
            onValueChangeFinished = {
                dragging = false
                onValueChange(dragged)
            },
            valueRange = valueRange.start.toFloat()..valueRange.endInclusive.toFloat(),
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
