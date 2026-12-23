package id.my.cryptbrn.edgeflow.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import id.my.cryptbrn.edgeflow.LOG_TAG
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec

internal class ActionExecutor(
    private val service: AccessibilityService,
    private val previousApp: () -> String?,
) {
    private val appContext: Context = service.applicationContext
    private val handler = Handler(Looper.getMainLooper())

    fun perform(spec: ActionSpec): Boolean {
        val action = spec.action
        if (action == Action.None) {
            return true
        }
        if (action.needsApp && spec.data.isEmpty()) {
            return false
        }
        try {
            return run(action, spec.data)
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Could not run $action", e)
            toast(R.string.toast_action_failed, appContext.getString(action.label))
            return false
        }
    }

    private fun run(action: Action, data: String): Boolean {
        if (action == Action.OpenApp) {
            return launchPackage(data)
        }
        if (action == Action.PreviousApp) {
            val pkg = previousApp()
            if (pkg != null && launchPackage(pkg)) {
                return true
            }
            return quickSwitch()
        }
        if (action == Action.QuickSwitch) {
            return quickSwitch()
        }
        if (action == Action.Assistant) {
            return start(Intent(Intent.ACTION_ASSIST))
        }
        if (action == Action.VoiceAssistant) {
            return start(Intent(Intent.ACTION_VOICE_COMMAND))
        }
        if (action == Action.VoiceSearch) {
            return start(Intent(Intent.ACTION_WEB_SEARCH))
        }
        if (action == Action.KeyboardPicker) {
            return showKeyboardPicker()
        }
        if (action == Action.VolumePanel) {
            showVolumePanel()
            return true
        }
        if (action == Action.RotationLock) {
            return toggleRotationLock()
        }
        if (action == Action.SplitScreen) {
            return toggleSplitScreen()
        }
        return performGlobalAction(action)
    }

    private fun performGlobalAction(action: Action): Boolean {
        var constant = -1
        if (action == Action.Home) {
            constant = AccessibilityService.GLOBAL_ACTION_HOME
        }
        if (action == Action.Back) {
            constant = AccessibilityService.GLOBAL_ACTION_BACK
        }
        if (action == Action.Recents) {
            constant = AccessibilityService.GLOBAL_ACTION_RECENTS
        }
        if (action == Action.Notifications) {
            constant = AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
        }
        if (action == Action.QuickSettings) {
            constant = AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
        }
        if (action == Action.PowerDialog) {
            constant = AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
        }
        if (action == Action.LockScreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            constant = AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
        }
        if (action == Action.Screenshot && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            constant = AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
        }
        var done = false
        if (constant >= 0) {
            done = service.performGlobalAction(constant)
        }
        if (done) {
            return true
        }
        if (action == Action.Home) {
            return start(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
        }
        Log.w(LOG_TAG, "The phone refused $action")
        toast(R.string.toast_action_refused)
        return false
    }

    private fun quickSwitch(): Boolean {
        if (!service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)) {
            return false
        }
        handler.postDelayed(
            {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            },
            QUICK_SWITCH_DELAY_MS,
        )
        return true
    }

    private fun toggleSplitScreen(): Boolean {
        if (service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)) {
            return true
        }
        Log.w(
            LOG_TAG,
            "The phone has no split-screen action for services, trying a swipe with three fingers",
        )
        return swipeUpWithThreeFingers()
    }

    private fun swipeUpWithThreeFingers(): Boolean {
        val metrics = appContext.resources.displayMetrics
        val from = metrics.heightPixels * 3 / 4f
        val to = metrics.heightPixels * 2 / 5f
        val builder = GestureDescription.Builder()
        for (share in intArrayOf(1, 4, 7)) {
            val x = metrics.widthPixels * share / 8f
            val path = Path()
            path.moveTo(x, from)
            path.lineTo(x, to)
            builder.addStroke(GestureDescription.StrokeDescription(path, 0L, SPLIT_SWIPE_MS))
        }
        return service.dispatchGesture(builder.build(), null, null)
    }

    private fun showKeyboardPicker(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return start(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        appContext.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        return true
    }

    private fun showVolumePanel() {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_SAME,
            AudioManager.FLAG_SHOW_UI,
        )
    }

    private fun launchPackage(pkg: String): Boolean {
        val intent = appContext.packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) {
            toast(R.string.toast_app_missing)
            return false
        }
        return start(intent)
    }

    private fun start(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            appContext.startActivity(intent)
            return true
        } catch (e: ActivityNotFoundException) {
            toast(R.string.toast_no_app_for_action)
            return false
        }
    }

    private fun toggleRotationLock(): Boolean {
        if (!Settings.System.canWrite(appContext)) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
            intent.data = Uri.parse("package:${appContext.packageName}")
            start(intent)
            toast(R.string.toast_allow_system_settings)
            return false
        }
        val resolver = appContext.contentResolver
        val auto = Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 0)
        var next = 1
        if (auto == 1) {
            next = 0
        }
        Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, next)
        var message = R.string.toast_rotation_unlocked
        if (next == 0) {
            message = R.string.toast_rotation_locked
        }
        toast(message)
        return true
    }

    private fun toast(message: Int, vararg args: Any) {
        Toast.makeText(appContext, appContext.getString(message, *args), Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val QUICK_SWITCH_DELAY_MS = 250L
        const val SPLIT_SWIPE_MS = 300L
    }
}
