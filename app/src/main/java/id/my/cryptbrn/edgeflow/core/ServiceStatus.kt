package id.my.cryptbrn.edgeflow.core

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

object ServiceStatus {
    val COMPONENT = ComponentName("id.my.cryptbrn.edgeflow", GestureService::class.java.name)

    fun flattened(): String {
        return COMPONENT.flattenToString()
    }

    fun isEnabled(context: Context): Boolean {
        val manager = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val enabled = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        for (info in enabled) {
            val resolve = info.resolveInfo
            if (resolve == null) {
                continue
            }
            val service = resolve.serviceInfo
            if (service == null) {
                continue
            }
            if (service.packageName == COMPONENT.packageName && service.name == COMPONENT.className) {
                return true
            }
        }
        return false
    }

    fun settingsIntent(context: Context): Intent {
        val intent = Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS")
        intent.putExtra("android.intent.extra.COMPONENT_NAME", COMPONENT.flattenToString())
        if (intent.resolveActivity(context.packageManager) == null) {
            return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        }
        return intent
    }
}
