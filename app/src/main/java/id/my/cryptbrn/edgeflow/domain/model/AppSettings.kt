package id.my.cryptbrn.edgeflow.domain.model

import kotlinx.serialization.Serializable

@Serializable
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
