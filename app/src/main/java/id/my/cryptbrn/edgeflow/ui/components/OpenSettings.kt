package id.my.cryptbrn.edgeflow.ui.components

import android.content.Context
import android.content.Intent
import android.util.Log
import id.my.cryptbrn.edgeflow.LOG_TAG

fun Context.openSettings(intents: List<Intent>): Boolean {
    for (intent in intents) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (e: Exception) {
            Log.d(LOG_TAG, "Could not open ${intent.action}")
        }
    }
    return false
}
