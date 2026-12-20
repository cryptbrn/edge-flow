package id.my.cryptbrn.edgeflow.core

import id.my.cryptbrn.edgeflow.R

enum class Edge(val label: Int, val alongStart: Int, val alongEnd: Int, val alongStartHint: Int, val alongEndHint: Int) {
    Bottom(R.string.edge_bottom, R.string.swipe_left, R.string.swipe_right, R.string.along_summary_left, R.string.along_summary_right),
    Left(R.string.edge_left, R.string.swipe_up, R.string.swipe_down, R.string.along_summary_up, R.string.along_summary_down),
    Right(R.string.edge_right, R.string.swipe_up, R.string.swipe_down, R.string.along_summary_up, R.string.along_summary_down),
    Top(R.string.edge_top, R.string.swipe_left, R.string.swipe_right, R.string.along_summary_left, R.string.along_summary_right);

    fun isHorizontal(): Boolean {
        return this == Bottom || this == Top
    }
}

data class Segment(
    val quick: ActionSpec = ActionSpec(),
    val hold: ActionSpec = ActionSpec(),
) {
    fun hasAction(): Boolean {
        return quick.isSet() || hold.isSet()
    }
}

data class TriggerConfig(
    val edge: Edge,
    val enabled: Boolean = true,
    val location: Int = Defaults.LOCATION,
    val size: Int = Defaults.SIZE,
    val thickness: Int = Defaults.THICKNESS,
    val opacity: Int = Defaults.OPACITY,
    val instantPrimary: Boolean = false,
    val instantSecondary: Boolean = false,
    val swipeStart: ActionSpec = ActionSpec(),
    val swipeEnd: ActionSpec = ActionSpec(),
    val segments: List<Segment> = listOf(Segment()),
) {
    fun hasAction(): Boolean {
        if (swipeStart.isSet() || swipeEnd.isSet()) {
            return true
        }
        for (segment in segments) {
            if (segment.hasAction()) {
                return true
            }
        }
        return false
    }

    fun segmentAt(offset: Float, zoneLength: Int): Int {
        val count = segments.size
        if (count == 0 || zoneLength <= 0) {
            return 0
        }
        val index = (offset / (zoneLength.toFloat() / count)).toInt()
        return index.coerceIn(0, count - 1)
    }
}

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
    val primaryColor: Int = Defaults.PRIMARY_COLOR,
    val accentColor: Int = Defaults.ACCENT_COLOR,
    val showOutline: Boolean = true,
    val scale: Int = Defaults.SCALE,
    val sound: Boolean = true,
    val vibration: VibrationMode = VibrationMode.Haptic,
    val holdDurationMs: Int = Defaults.HOLD_DURATION_MS,
    val pauseOnLockScreen: Boolean = true,
    val pauseInImmersiveMode: Boolean = false,
    val pauseWithKeyboard: Boolean = false,
    val appRuleMode: AppRuleMode = AppRuleMode.Everywhere,
    val listedApps: Set<String> = emptySet(),
)
