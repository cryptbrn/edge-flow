package id.my.cryptbrn.edgeflow.core.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.actions.ActionExecutor
import id.my.cryptbrn.edgeflow.core.config.ConfigStore
import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.overlay.OverlayController
import id.my.cryptbrn.edgeflow.core.overlay.OverlayHost
import id.my.cryptbrn.edgeflow.core.rules.AppHistory
import id.my.cryptbrn.edgeflow.core.rules.foregroundPackageOf

class GestureService : AccessibilityService(), OverlayHost, SharedPreferences.OnSharedPreferenceChangeListener {
    override val serviceContext: Context
        get() {
            return this
        }

    override val store: ConfigStore by lazy { ConfigStore(this) }
    private val history = AppHistory()
    private val keyboardPackages = HashSet<String>()
    private val executor: ActionExecutor by lazy {
        ActionExecutor(
            service = this,
            previousApp = { previousAppPackage() },
        )
    }
    private val controller: OverlayController by lazy { OverlayController(this) }

    override var immersive = false
    override var keyboardOpen = false
    override var keyguardLocked = false
        private set
    override var foregroundPackage: String? = null
        private set

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            onScreenEvent(intent.action)
        }
    }

    override fun onServiceConnected() {
        store.addListener(this)
        registerScreenReceiver()
        loadKeyboards()
        refreshKeyguard()
        controller.start()
        Log.i(TAG, "Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }
        val pkg = foregroundPackageOf(event.packageName?.toString(), packageName)
        if (pkg == null || pkg in keyboardPackages) {
            return
        }
        history.push(pkg)
        if (foregroundPackage != pkg) {
            foregroundPackage = pkg
            controller.scheduleRefresh()
        }
    }

    override fun onInterrupt() {
    }

    override fun onSharedPreferenceChanged(prefs: SharedPreferences?, key: String?) {
        controller.scheduleRefresh()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        controller.scheduleRefresh()
    }

    override fun onDestroy() {
        if (controller.isStarted()) {
            controller.stop()
        }
        store.removeListener(this)
        try {
            unregisterReceiver(screenReceiver)
        } catch (e: IllegalArgumentException) {
        }
        super.onDestroy()
    }

    override fun runAction(spec: ActionSpec) {
        var detail = ""
        if (spec.data.isNotEmpty()) {
            detail = " for ${spec.data}"
        }
        Log.i(TAG, "Run ${spec.action}$detail")
        if (spec.action == Action.ToggleGestures) {
            toggleGestures()
            return
        }
        executor.perform(spec)
    }

    override fun replayGesture(gesture: GestureDescription, callback: AccessibilityService.GestureResultCallback): Boolean {
        return dispatchGesture(gesture, callback, null)
    }

    fun toggleGestures() {
        var enabled = false
        store.updateSettings { current ->
            enabled = !current.enabled
            current.copy(enabled = enabled)
        }
        var message = R.string.toast_gestures_off
        if (enabled) {
            message = R.string.toast_gestures_on
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun previousAppPackage(): String? {
        return history.previous()
    }

    private fun onScreenEvent(action: String?) {
        if (action == Intent.ACTION_SCREEN_OFF) {
            keyguardLocked = true
            controller.setScreenOn(false)
        } else {
            if (action == Intent.ACTION_SCREEN_ON) {
                controller.setScreenOn(true)
            }
            refreshKeyguard()
        }
        controller.scheduleRefresh()
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter()
        filter.addAction(Intent.ACTION_SCREEN_OFF)
        filter.addAction(Intent.ACTION_SCREEN_ON)
        filter.addAction(Intent.ACTION_USER_PRESENT)
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    private fun loadKeyboards() {
        val keyboards = getSystemService(InputMethodManager::class.java).enabledInputMethodList
        for (keyboard in keyboards) {
            keyboardPackages.add(keyboard.packageName)
        }
    }

    private fun refreshKeyguard() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (keyguard == null) {
            keyguardLocked = false
            return
        }
        keyguardLocked = keyguard.isKeyguardLocked
    }

    companion object {
        private const val TAG = "EdgeFlow"
    }
}
