package id.my.cryptbrn.edgeflow.core.rules

import id.my.cryptbrn.edgeflow.core.model.AppRuleMode

data class PauseRules(
    val onLockScreen: Boolean = true,
    val inImmersiveMode: Boolean = false,
    val withKeyboard: Boolean = false,
    val appRuleMode: AppRuleMode = AppRuleMode.Everywhere,
    val listedApps: Set<String> = emptySet(),
)

data class Situation(
    val keyguardLocked: Boolean = false,
    val immersive: Boolean = false,
    val keyboardOpen: Boolean = false,
    val foregroundPackage: String? = null,
)

internal fun isPaused(rules: PauseRules, situation: Situation, enabled: Boolean): Boolean {
    if (!enabled) {
        return true
    }
    if (rules.onLockScreen && situation.keyguardLocked) {
        return true
    }
    if (rules.inImmersiveMode && situation.immersive) {
        return true
    }
    if (rules.withKeyboard && situation.keyboardOpen) {
        return true
    }
    val pkg = situation.foregroundPackage
    if (pkg == null) {
        return false
    }
    if (pkg in sensitivePackages) {
        return true
    }
    if (rules.appRuleMode == AppRuleMode.PauseInList) {
        return pkg in rules.listedApps
    }
    if (rules.appRuleMode == AppRuleMode.OnlyInList) {
        return pkg !in rules.listedApps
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

internal class AppHistory {
    private val packages = ArrayList<String>()

    fun current(): String? {
        if (packages.isEmpty()) {
            return null
        }
        return packages[0]
    }

    fun previous(): String? {
        if (packages.size < 2) {
            return null
        }
        return packages[1]
    }

    fun size(): Int {
        return packages.size
    }

    fun push(pkg: String) {
        if (packages.isNotEmpty() && packages[0] == pkg) {
            return
        }
        packages.remove(pkg)
        packages.add(0, pkg)
        while (packages.size > MAX) {
            packages.removeAt(packages.size - 1)
        }
    }

    companion object {
        const val MAX = 8
    }
}
