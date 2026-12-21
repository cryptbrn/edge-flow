package id.my.cryptbrn.edgeflow.core.config

import android.content.Context
import android.content.SharedPreferences
import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.AnimationStyle
import id.my.cryptbrn.edgeflow.core.model.AppRuleMode
import id.my.cryptbrn.edgeflow.core.model.AppSettings
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig
import id.my.cryptbrn.edgeflow.core.model.VibrationMode

class ConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun trigger(edge: Edge): TriggerConfig {
        val key = edge.name.lowercase()
        val defaults = Defaults.trigger(edge)
        return TriggerConfig(
            edge = edge,
            enabled = prefs.getBoolean("trigger_${key}_enabled", defaults.enabled),
            location = prefs.getInt("trigger_${key}_location", defaults.location),
            size = prefs.getInt("trigger_${key}_size", defaults.size),
            thickness = prefs.getInt("trigger_${key}_thickness", defaults.thickness),
            opacity = prefs.getInt("trigger_${key}_opacity", defaults.opacity),
            coverBar = prefs.getBoolean("trigger_${key}_cover_bar", true),
            instantPrimary = prefs.getBoolean("trigger_${key}_instant_primary", false),
            instantSecondary = prefs.getBoolean("trigger_${key}_instant_secondary", false),
            swipeStart = readSpec("trigger_${key}_swipe_start", defaults.swipeStart),
            swipeEnd = readSpec("trigger_${key}_swipe_end", defaults.swipeEnd),
            segments = SegmentCodec.decode(prefs.getString("trigger_${key}_segments", null), defaults.segments),
        )
    }

    fun triggers(): Map<Edge, TriggerConfig> {
        val result = HashMap<Edge, TriggerConfig>()
        for (edge in Edge.entries) {
            result[edge] = trigger(edge)
        }
        return result
    }

    fun save(trigger: TriggerConfig) {
        val key = trigger.edge.name.lowercase()
        val editor = prefs.edit()
        editor.putBoolean("trigger_${key}_enabled", trigger.enabled)
        editor.putInt("trigger_${key}_location", trigger.location)
        editor.putInt("trigger_${key}_size", trigger.size)
        editor.putInt("trigger_${key}_thickness", trigger.thickness)
        editor.putInt("trigger_${key}_opacity", trigger.opacity)
        editor.putBoolean("trigger_${key}_cover_bar", trigger.coverBar)
        editor.putBoolean("trigger_${key}_instant_primary", trigger.instantPrimary)
        editor.putBoolean("trigger_${key}_instant_secondary", trigger.instantSecondary)
        writeSpec(editor, "trigger_${key}_swipe_start", trigger.swipeStart)
        writeSpec(editor, "trigger_${key}_swipe_end", trigger.swipeEnd)
        editor.putString("trigger_${key}_segments", SegmentCodec.encode(trigger.segments))
        editor.apply()
    }

    fun settings(): AppSettings {
        var listed = emptySet<String>()
        val stored = prefs.getStringSet("listed_apps", null)
        if (stored != null) {
            listed = stored.toSet()
        }
        return AppSettings(
            enabled = prefs.getBoolean("enabled", true),
            animation = AnimationStyle.fromName(prefs.getString("animation", null)),
            primaryColor = prefs.getInt("primary_color", AppSettings.DEFAULT_PRIMARY_COLOR),
            accentColor = prefs.getInt("accent_color", AppSettings.DEFAULT_ACCENT_COLOR),
            showOutline = prefs.getBoolean("show_outline", true),
            scale = prefs.getInt("scale", AppSettings.DEFAULT_SCALE),
            sound = prefs.getBoolean("sound", true),
            vibration = VibrationMode.fromName(prefs.getString("vibration", null)),
            holdDurationMs = prefs.getInt("hold_duration", AppSettings.DEFAULT_HOLD_DURATION_MS),
            pauseOnLockScreen = prefs.getBoolean("pause_lock_screen", true),
            pauseInImmersiveMode = prefs.getBoolean("pause_immersive", false),
            pauseWithKeyboard = prefs.getBoolean("pause_keyboard", false),
            appRuleMode = AppRuleMode.fromName(prefs.getString("app_rule_mode", null)),
            listedApps = listed,
        )
    }

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        saveSettings(change(settings()))
    }

    fun saveSettings(settings: AppSettings) {
        val editor = prefs.edit()
        editor.putBoolean("enabled", settings.enabled)
        editor.putString("animation", settings.animation.name)
        editor.putInt("primary_color", settings.primaryColor)
        editor.putInt("accent_color", settings.accentColor)
        editor.putBoolean("show_outline", settings.showOutline)
        editor.putInt("scale", settings.scale)
        editor.putBoolean("sound", settings.sound)
        editor.putString("vibration", settings.vibration.name)
        editor.putInt("hold_duration", settings.holdDurationMs)
        editor.putBoolean("pause_lock_screen", settings.pauseOnLockScreen)
        editor.putBoolean("pause_immersive", settings.pauseInImmersiveMode)
        editor.putBoolean("pause_keyboard", settings.pauseWithKeyboard)
        editor.putString("app_rule_mode", settings.appRuleMode.name)
        editor.putStringSet("listed_apps", settings.listedApps)
        editor.apply()
    }

    fun addListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun removeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private fun readSpec(key: String, fallback: ActionSpec): ActionSpec {
        val action = prefs.getString("${key}_action", null)
        if (action == null) {
            return fallback
        }
        return ActionSpec(Action.fromName(action), prefs.getString("${key}_data", null).orEmpty())
    }

    private fun writeSpec(editor: SharedPreferences.Editor, key: String, spec: ActionSpec) {
        editor.putString("${key}_action", spec.action.name)
        editor.putString("${key}_data", spec.data)
    }

    companion object {
        const val PREFS = "fluid_nav"
    }
}
