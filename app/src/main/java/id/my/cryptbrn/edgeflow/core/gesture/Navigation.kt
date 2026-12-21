package id.my.cryptbrn.edgeflow.core.gesture

import android.content.Context
import android.provider.Settings

fun Context.usesGestureNavigation(): Boolean {
    val mode = Settings.Secure.getInt(contentResolver, NAVIGATION_MODE, NAVIGATION_GESTURES)
    return mode == NAVIGATION_GESTURES
}

private const val NAVIGATION_MODE = "navigation_mode"
private const val NAVIGATION_GESTURES = 2
