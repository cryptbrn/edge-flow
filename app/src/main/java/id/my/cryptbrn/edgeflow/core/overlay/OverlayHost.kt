package id.my.cryptbrn.edgeflow.core.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import id.my.cryptbrn.edgeflow.core.config.ConfigStore
import id.my.cryptbrn.edgeflow.core.model.ActionSpec

internal interface OverlayHost {
    val serviceContext: Context
    val store: ConfigStore
    val keyguardLocked: Boolean

    var immersive: Boolean
    var keyboardOpen: Boolean

    val foregroundPackage: String?

    fun runAction(spec: ActionSpec)

    fun replayGesture(gesture: GestureDescription, callback: AccessibilityService.GestureResultCallback): Boolean
}
