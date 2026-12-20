package id.my.cryptbrn.edgeflow.ui

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.Action
import id.my.cryptbrn.edgeflow.core.ActionSpec
import id.my.cryptbrn.edgeflow.core.Edge
import id.my.cryptbrn.edgeflow.core.InstalledApp

@Composable
fun SectionTitle(title: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 4.dp),
    )
}

@Composable
fun SectionIntro(text: Int) {
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun SwitchRow(
    title: Int,
    summary: Int?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            if (summary != null) {
                Text(
                    stringResource(summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun SliderRow(
    title: Int,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    intro: Int? = null,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                valueText,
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
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun actionName(spec: ActionSpec, appLabel: (String) -> String): String {
    val name = stringResource(spec.action.label)
    if (spec.action == Action.OpenApp && spec.data.isNotEmpty()) {
        return stringResource(R.string.action_with_app, name, appLabel(spec.data))
    }
    return name
}

@Composable
fun actionPainter(spec: ActionSpec, appIcon: (String) -> Painter?): Painter? {
    if (spec.action == Action.OpenApp && spec.data.isNotEmpty()) {
        return appIcon(spec.data)
    }
    return painterResource(spec.action.icon)
}

@Composable
fun ActionRow(
    title: Int,
    summary: String?,
    icon: Painter?,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                val tint = MaterialTheme.colorScheme.onSecondaryContainer
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            var tint = MaterialTheme.colorScheme.onSurface
            if (!enabled) {
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            }
            Text(
                stringResource(title),
                style = MaterialTheme.typography.bodyLarge,
                color = tint,
            )
            if (summary != null) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun AppIcon(app: InstalledApp, size: androidx.compose.ui.unit.Dp = 40.dp) {
    val painter = remember(app.icon) { app.icon?.let { BitmapPainter(it.asImageBitmap()) } }
    if (painter != null) {
        Image(painter = painter, contentDescription = null, modifier = Modifier.size(size))
    } else {
        Spacer(Modifier.size(size))
    }
}

@Composable
fun EdgeGlyph(edge: Edge, active: Boolean, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val zone: Color
    if (active) {
        zone = MaterialTheme.colorScheme.primary
    } else {
        zone = MaterialTheme.colorScheme.outlineVariant
    }
    Canvas(modifier.size(36.dp)) {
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
        val margin = 7.dp.toPx()
        if (edge == Edge.Bottom || edge == Edge.Top) {
            val y: Float
            if (edge == Edge.Bottom) {
                y = inset + bodyHeight - bar
            } else {
                y = inset
            }
            drawRoundRect(zone, Offset(inset + margin, y), Size(bodyWidth - margin * 2, bar), CornerRadius(bar / 2, bar / 2))
        } else {
            val x: Float
            if (edge == Edge.Left) {
                x = inset
            } else {
                x = inset + bodyWidth - bar
            }
            drawRoundRect(zone, Offset(x, inset + margin), Size(bar, bodyHeight - margin * 2), CornerRadius(bar / 2, bar / 2))
        }
    }
}

fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.d("EdgeFlow", "Could not open ${intent.action}")
    }
}
