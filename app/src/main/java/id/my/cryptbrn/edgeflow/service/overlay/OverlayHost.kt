package id.my.cryptbrn.edgeflow.service.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec

internal interface OverlayHost {
    val serviceContext: Context

    fun runAction(spec: ActionSpec)

    fun replayGesture(
        gesture: GestureDescription,
        callback: AccessibilityService.GestureResultCallback,
    ): Boolean
}
