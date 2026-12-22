package id.my.cryptbrn.edgeflow.domain.rules

import id.my.cryptbrn.edgeflow.domain.model.AppRuleMode
import id.my.cryptbrn.edgeflow.domain.model.AppSettings

internal fun isPaused(settings: AppSettings, situation: Situation): Boolean {
    if (!settings.enabled) {
        return true
    }
    if (settings.pauseOnLockScreen && situation.keyguardLocked) {
        return true
    }
    if (settings.pauseInImmersiveMode && situation.immersive) {
        return true
    }
    if (settings.pauseWithKeyboard && situation.keyboardOpen) {
        return true
    }
    val pkg = situation.foregroundPackage
    if (pkg == null) {
        return false
    }

    if (pkg in sensitivePackages) {
        return true
    }
    if (settings.appRuleMode == AppRuleMode.PauseInList) {
        return pkg in settings.listedApps
    }
    if (settings.appRuleMode == AppRuleMode.OnlyInList) {
        return pkg !in settings.listedApps
    }
    return false
}

private val systemPackages = setOf("com.android.systemui", "android")

private val sensitivePackages = setOf(
    "com.android.packageinstaller",
    "com.google.android.packageinstaller",
    "com.android.permissioncontroller",
    "com.google.android.permissioncontroller",
    "com.android.sec.permissioncontroller",
    "com.android.intentresolver",
    "com.google.android.intentresolver",
)

internal fun foregroundPackageOf(eventPackage: String?, ownPackage: String): String? {
    if (eventPackage == null) {
        return null
    }
    if (eventPackage == ownPackage) {
        return null
    }
    if (eventPackage in systemPackages) {
        return null
    }
    return eventPackage
}
