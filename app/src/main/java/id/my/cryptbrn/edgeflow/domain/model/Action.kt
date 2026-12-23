package id.my.cryptbrn.edgeflow.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R
import kotlinx.serialization.Serializable

@Serializable
enum class Action(
    @StringRes val label: Int,
    @StringRes val description: Int,
    @DrawableRes val icon: Int,
    val needsApp: Boolean = false,
) {
    None(R.string.action_none, R.string.action_none_desc, R.drawable.ic_action_none),
    Home(R.string.action_home, R.string.action_home_desc, R.drawable.ic_action_home),
    Back(R.string.action_back, R.string.action_back_desc, R.drawable.ic_action_back),
    Recents(R.string.action_recents, R.string.action_recents_desc, R.drawable.ic_action_recents),
    PreviousApp(
        R.string.action_previous_app,
        R.string.action_previous_app_desc,
        R.drawable.ic_action_previous_app,
    ),
    QuickSwitch(
        R.string.action_quick_switch,
        R.string.action_quick_switch_desc,
        R.drawable.ic_action_quick_switch,
    ),
    Notifications(
        R.string.action_notifications,
        R.string.action_notifications_desc,
        R.drawable.ic_action_notifications,
    ),
    QuickSettings(
        R.string.action_quick_settings,
        R.string.action_quick_settings_desc,
        R.drawable.ic_action_quick_settings,
    ),
    PowerDialog(
        R.string.action_power_dialog,
        R.string.action_power_dialog_desc,
        R.drawable.ic_action_power,
    ),
    Screenshot(
        R.string.action_screenshot,
        R.string.action_screenshot_desc,
        R.drawable.ic_action_screenshot,
    ),
    LockScreen(
        R.string.action_lock_screen,
        R.string.action_lock_screen_desc,
        R.drawable.ic_action_lock,
    ),
    SplitScreen(
        R.string.action_split_screen,
        R.string.action_split_screen_desc,
        R.drawable.ic_action_split_screen,
    ),
    KeyboardPicker(
        R.string.action_keyboard_picker,
        R.string.action_keyboard_picker_desc,
        R.drawable.ic_action_keyboard,
    ),
    VolumePanel(
        R.string.action_volume_panel,
        R.string.action_volume_panel_desc,
        R.drawable.ic_action_volume,
    ),
    RotationLock(
        R.string.action_rotation_lock,
        R.string.action_rotation_lock_desc,
        R.drawable.ic_action_rotation,
    ),
    OpenApp(
        R.string.action_open_app,
        R.string.action_open_app_desc,
        R.drawable.ic_action_app,
        needsApp = true,
    ),
    Assistant(
        R.string.action_assistant,
        R.string.action_assistant_desc,
        R.drawable.ic_action_assistant,
    ),
    VoiceAssistant(
        R.string.action_voice_assistant,
        R.string.action_voice_assistant_desc,
        R.drawable.ic_action_voice,
    ),
    VoiceSearch(
        R.string.action_voice_search,
        R.string.action_voice_search_desc,
        R.drawable.ic_action_voice_search,
    ),
    ToggleGestures(
        R.string.action_toggle_gestures,
        R.string.action_toggle_gestures_desc,
        R.drawable.ic_action_toggle,
    ),
}
