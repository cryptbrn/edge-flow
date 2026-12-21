package id.my.cryptbrn.edgeflow.util

import android.content.Context
import android.content.Intent
import android.util.Log

fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.d(LOG_TAG, "Could not open ${intent.action}")
    }
}
