package id.my.cryptbrn.edgeflow.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import id.my.cryptbrn.edgeflow.LOG_TAG
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository
import id.my.cryptbrn.edgeflow.domain.rules.AppHistory
import id.my.cryptbrn.edgeflow.domain.rules.foregroundPackageOf
import id.my.cryptbrn.edgeflow.service.overlay.OverlayController
import id.my.cryptbrn.edgeflow.service.overlay.OverlayHost
import id.my.cryptbrn.edgeflow.ui.feedback.ActionIcons
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class GestureService : AccessibilityService(), OverlayHost {
    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var systemState: SystemStateRepository

    @Inject
    lateinit var icons: ActionIcons

    private val scope: CoroutineScope = serviceScope()
    private val history = AppHistory()
    private val keyboardPackages = HashSet<String>()
    private var controller: OverlayController? = null
    private val executor: ActionExecutor by lazy {
        ActionExecutor(
            service = this,
            previousApp = {
                history.previous()
            },
        )
    }

    override val serviceContext: Context
        get() {
            return this
        }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            onScreenEvent(intent.action)
        }
    }

    override fun onServiceConnected() {
        registerScreenReceiver()
        loadKeyboards()

        val overlays = OverlayController(host = this, icons = icons, systemState = systemState)
        controller = overlays
        overlays.onKeyguard(isKeyguardLocked())
        overlays.start()
        scope.launch {
            settings.config.collect { config ->
                overlays.applyConfig(config)
            }
        }
        Log.i(LOG_TAG, "Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }
        controller?.onKeyguard(isKeyguardLocked())
        val pkg = foregroundPackageOf(event.packageName?.toString())
        if (pkg == null || pkg in keyboardPackages) {
            return
        }
        history.push(pkg)
        controller?.onForegroundApp(pkg)
    }

    override fun onInterrupt() {
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        controller?.relayout()
    }

    override fun onDestroy() {
        scope.cancel()
        val overlays = controller
        if (overlays != null) {
            overlays.stop()
            controller = null
        }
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
        Log.i(LOG_TAG, "Run ${spec.action}$detail")
        if (spec.action == Action.ToggleGestures) {
            toggleGestures()
            return
        }
        executor.perform(spec)
    }

    override fun replayGesture(
        gesture: GestureDescription,
        callback: AccessibilityService.GestureResultCallback,
    ): Boolean {
        return dispatchGesture(gesture, callback, null)
    }

    private fun toggleGestures() {
        scope.launch {
            val enabled = settings.toggleGestures()
            var message = R.string.toast_gestures_off
            if (enabled) {
                message = R.string.toast_gestures_on
            }
            Toast.makeText(this@GestureService, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun onScreenEvent(action: String?) {
        val overlays = controller
        if (overlays == null) {
            return
        }
        if (action == Intent.ACTION_SCREEN_OFF) {
            overlays.onKeyguard(true)
            overlays.onScreenOn(false)
        } else {
            if (action == Intent.ACTION_SCREEN_ON) {
                overlays.onScreenOn(true)
            }
            overlays.onKeyguard(isKeyguardLocked())
        }
        overlays.relayout()
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter()
        filter.addAction(Intent.ACTION_SCREEN_OFF)
        filter.addAction(Intent.ACTION_SCREEN_ON)
        filter.addAction(Intent.ACTION_USER_PRESENT)
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    private fun loadKeyboards() {
        val keyboards = getSystemService(InputMethodManager::class.java).enabledInputMethodList
        for (keyboard in keyboards) {
            keyboardPackages.add(keyboard.packageName)
        }
    }

    private fun isKeyguardLocked(): Boolean {
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (keyguard == null) {
            return false
        }
        return keyguard.isKeyguardLocked
    }
}
