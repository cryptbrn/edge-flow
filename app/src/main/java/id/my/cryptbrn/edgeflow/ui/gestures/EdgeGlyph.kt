package id.my.cryptbrn.edgeflow.ui.gestures

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.domain.model.Edge

@Composable
fun EdgeGlyph(edge: Edge, active: Boolean, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    var zone = MaterialTheme.colorScheme.outlineVariant
    if (active) {
        zone = MaterialTheme.colorScheme.primary
    }
    Canvas(modifier.size(GLYPH_WIDTH, GLYPH_HEIGHT)) {
        val inset = 3.dp.toPx()
        val radius = 5.dp.toPx()
        val bodyWidth = size.width - inset * 2
        val bodyHeight = size.height - inset * 2
        drawRoundRect(
            color = outline,
            topLeft = Offset(inset, inset),
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(1.5.dp.toPx()),
        )
        val bar = 3.dp.toPx()
        val margin = 4.dp.toPx()
        if (edge == Edge.Bottom || edge == Edge.Top) {
            var y = inset + bodyHeight - bar
            if (edge == Edge.Top) {
                y = inset
            }
            drawRoundRect(
                color = zone,
                topLeft = Offset(inset + margin, y),
                size = Size(bodyWidth - margin * 2, bar),
                cornerRadius = CornerRadius(bar / 2, bar / 2),
            )
        } else {
            var x = inset + bodyWidth - bar
            if (edge == Edge.Left) {
                x = inset
            }
            drawRoundRect(
                color = zone,
                topLeft = Offset(x, inset + margin),
                size = Size(bar, bodyHeight - margin * 2),
                cornerRadius = CornerRadius(bar / 2, bar / 2),
            )
        }
    }
}

private val GLYPH_WIDTH = 24.dp
private val GLYPH_HEIGHT = 36.dp
