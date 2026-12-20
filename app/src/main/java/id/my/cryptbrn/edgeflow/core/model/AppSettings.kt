package id.my.cryptbrn.edgeflow.core.model

import id.my.cryptbrn.edgeflow.R

enum class AnimationStyle(val label: Int) {
    Fluid(R.string.animation_fluid),
    Teardrop(R.string.animation_teardrop),
    Bubble(R.string.animation_bubble),
    Icon(R.string.animation_icon),
    None(R.string.animation_none);

    companion object {
        fun fromName(name: String?): AnimationStyle {
            if (name == null) {
                return Fluid
            }
            for (style in entries) {
                if (style.name == name) {
                    return style
                }
            }
            return Fluid
        }
    }
}

enum class VibrationMode(val label: Int) {
    Off(R.string.vibration_off),

    Haptic(R.string.vibration_haptic),
    Strong(R.string.vibration_strong);

    companion object {
        fun fromName(name: String?): VibrationMode {
            if (name == null) {
                return Haptic
            }
            for (mode in entries) {
                if (mode.name == name) {
                    return mode
                }
            }
            return Haptic
        }
    }
}

enum class AppRuleMode(val label: Int) {
    Everywhere(R.string.app_rule_everywhere),
    PauseInList(R.string.app_rule_pause_in_list),
    OnlyInList(R.string.app_rule_only_in_list);

    companion object {
        fun fromName(name: String?): AppRuleMode {
            if (name == null) {
                return Everywhere
            }
            for (mode in entries) {
                if (mode.name == name) {
                    return mode
                }
            }
            return Everywhere
        }
    }
}

data class AppSettings(
    val enabled: Boolean = true,
    val animation: AnimationStyle = AnimationStyle.Fluid,

    val primaryColor: Int = DEFAULT_PRIMARY_COLOR,

    val accentColor: Int = DEFAULT_ACCENT_COLOR,
    val showOutline: Boolean = true,

    val scale: Int = DEFAULT_SCALE,
    val sound: Boolean = true,
    val vibration: VibrationMode = VibrationMode.Haptic,

    val holdDurationMs: Int = DEFAULT_HOLD_DURATION_MS,
    val pauseOnLockScreen: Boolean = true,
    val pauseInImmersiveMode: Boolean = false,
    val pauseWithKeyboard: Boolean = false,
    val appRuleMode: AppRuleMode = AppRuleMode.Everywhere,
    val listedApps: Set<String> = emptySet(),
) {
    companion object {
        const val DEFAULT_PRIMARY_COLOR: Int = 0xFF000000.toInt()
        const val DEFAULT_ACCENT_COLOR: Int = 0xFFFFFFFF.toInt()
        const val DEFAULT_SCALE = 85
        const val DEFAULT_HOLD_DURATION_MS = 150
    }
}
