package id.my.cryptbrn.edgeflow.core

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.app.KeyguardManager
import android.view.accessibility.AccessibilityEvent
import android.util.Log
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import id.my.cryptbrn.edgeflow.R

class GestureService : AccessibilityService(), SharedPreferences.OnSharedPreferenceChangeListener {
    internal lateinit var store: ConfigStore
    private val history = AppHistory()
    private lateinit var executor: ActionExecutor
    private lateinit var controller: OverlayController
    private val keyboardPackages = HashSet<String>()

    internal var keyguardLocked = false
        private set
    internal var keyboardOpen = false
    internal var immersive = false
    internal var foregroundPackage: String? = null
        private set

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            if (action == Intent.ACTION_SCREEN_OFF) {
                keyguardLocked = true
            } else {
                refreshKeyguard()
            }
            controller.scheduleRefresh()
        }
    }

    override fun onServiceConnected() {
        store = ConfigStore(this)
        executor = ActionExecutor(this) { history.previous() }
        controller = OverlayController(this)
        store.addListener(this)
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val keyboards = getSystemService(InputMethodManager::class.java).enabledInputMethodList
        for (keyboard in keyboards) {
            keyboardPackages.add(keyboard.packageName)
        }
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
        if (::controller.isInitialized) {
            controller.stop()
        }
        if (::store.isInitialized) {
            store.removeListener(this)
        }
        runCatching { unregisterReceiver(screenReceiver) }
        super.onDestroy()
    }

    internal fun runAction(spec: ActionSpec) {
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

    private fun refreshKeyguard() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        keyguardLocked = keyguard?.isKeyguardLocked == true
    }

    companion object {
        private const val TAG = "EdgeFlow"
    }
}
