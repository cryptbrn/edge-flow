package id.my.cryptbrn.edgeflow.core.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

object ServiceStatus {
    val COMPONENT = ComponentName("id.my.cryptbrn.edgeflow", GestureService::class.java.name)

    fun isEnabled(context: Context): Boolean {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        if (manager == null) {
            return false
        }
        val enabled = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        for (info in enabled) {
            if (isThisService(info)) {
                return true
            }
        }
        return false
    }

    fun settingsIntent(context: Context): Intent {
        val details = Intent(DETAILS_ACTION)
        details.putExtra(COMPONENT_EXTRA, COMPONENT.flattenToString())
        if (details.resolveActivity(context.packageManager) != null) {
            return details
        }
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }

    private fun isThisService(info: AccessibilityServiceInfo): Boolean {
        val resolve = info.resolveInfo
        if (resolve == null) {
            return false
        }
        val service = resolve.serviceInfo
        if (service == null) {
            return false
        }
        if (service.packageName != COMPONENT.packageName) {
            return false
        }
        return service.name == COMPONENT.className
    }

    private const val DETAILS_ACTION = "android.settings.ACCESSIBILITY_DETAILS_SETTINGS"
    private const val COMPONENT_EXTRA = "android.intent.extra.COMPONENT_NAME"
}
