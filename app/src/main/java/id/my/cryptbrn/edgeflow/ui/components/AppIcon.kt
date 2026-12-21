package id.my.cryptbrn.edgeflow.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp

internal fun InstalledApp.painterOf(): BitmapPainter? {
    val bitmap = icon
    if (bitmap == null) {
        return null
    }
    return BitmapPainter(bitmap.asImageBitmap())
}

@Composable
fun AppIcon(app: InstalledApp, size: Dp = 40.dp) {
    val painter = remember(app.icon) {
        app.painterOf()
    }
    if (painter != null) {
        Image(painter = painter, contentDescription = null, modifier = Modifier.size(size))
    } else {
        Spacer(Modifier.size(size))
    }
}
