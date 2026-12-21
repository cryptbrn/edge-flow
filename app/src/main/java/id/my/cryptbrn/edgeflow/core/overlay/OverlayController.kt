package id.my.cryptbrn.edgeflow.core.overlay

import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.WindowManager
import id.my.cryptbrn.edgeflow.core.gesture.GestureEvent
import id.my.cryptbrn.edgeflow.core.gesture.ScreenInfo
import id.my.cryptbrn.edgeflow.core.gesture.Zones
import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec
import id.my.cryptbrn.edgeflow.core.model.AnimationStyle
import id.my.cryptbrn.edgeflow.core.model.AppSettings
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig
import id.my.cryptbrn.edgeflow.core.rules.PauseRules
import id.my.cryptbrn.edgeflow.core.rules.Situation
import id.my.cryptbrn.edgeflow.core.rules.isPaused

internal class OverlayController(private val host: OverlayHost) : TriggerOverlay.Host {
    private val windows = OverlayWindows(host.serviceContext)
    private val tone = GestureTone(host.serviceContext)
    private val feedback = FeedbackView(host.serviceContext)
    private val driver = GestureDriver(
        feedback = feedback,
        animationOn = { settings.animation != AnimationStyle.None },
        iconFor = { spec ->
            iconFor(spec)
        },
        onTick = {
            tone.tick(feedbackView())
        },
        onAction = { spec ->
            runAction(spec)
        },
        onUnusedTouch = { x, y, heldMs ->
            handTouchToApp(x, y, heldMs)
        },
    )
    private val probe = ScreenProbe(windows, host) {
        refreshLater()
    }
    private val replay = TapReplay(host, windows) { trigger ->
        triggerParams[trigger.config.edge]
    }

    private val triggers = HashMap<Edge, TriggerOverlay>()
    private val triggerParams = HashMap<Edge, WindowManager.LayoutParams>()
    private val handler = Handler(Looper.getMainLooper())
    private val refreshNow = Runnable {
        refresh()
    }
    private val refreshSoon = Runnable {
        refresh()
    }

    private var settings: AppSettings = AppSettings()
    private var paused = true
    private var activeTrigger: TriggerOverlay? = null
    private var feedbackParams: WindowManager.LayoutParams? = null
    private var started = false

    fun start() {
        started = true
        feedback.onShow = {
            showFeedback()
        }
        feedback.onIdle = {
            feedback.visibility = View.GONE
        }
        windows.watchDisplay {
            scheduleRefresh()
        }
        probe.start()
        refresh()
    }

    fun setScreenOn(on: Boolean) {
        probe.setScreenOn(on)
    }

    fun stop() {
        if (!started) {
            return
        }
        started = false
        handler.removeCallbacks(refreshNow)
        handler.removeCallbacks(refreshSoon)
        driver.abort()
        probe.stop()
        windows.stopWatchingDisplay()
        if (feedbackParams != null) {
            windows.remove(feedback)
            feedbackParams = null
        }
        for (edge in Edge.entries) {
            removeTrigger(edge)
        }
        activeTrigger = null
    }

    fun isStarted(): Boolean {
        return started
    }

    fun scheduleRefresh() {
        handler.removeCallbacks(refreshNow)
        handler.post(refreshNow)
    }

    fun refresh() {
        val stored = host.store.settings()
        settings = stored
        tone.configure(stored)
        feedback.configure(stored)
        paused = isPaused(rules(stored), situation(), stored.enabled)

        val configs = host.store.triggers()
        val screen = probe.screen()
        for (edge in Edge.entries) {
            placeTrigger(edge, configs.getValue(edge), screen)
        }
        if (paused) {
            driver.abort()
        }
        Log.d(
            TAG,
            "Refresh: paused=$paused screen=${screen.width}x${screen.height} " +
                "keyboardTop=${screen.keyboardTop} strips=${triggers.keys}",
        )
    }

    private fun rules(settings: AppSettings): PauseRules {
        return PauseRules(
            onLockScreen = settings.pauseOnLockScreen,
            inImmersiveMode = settings.pauseInImmersiveMode,
            withKeyboard = settings.pauseWithKeyboard,
            appRuleMode = settings.appRuleMode,
            listedApps = settings.listedApps,
        )
    }

    private fun situation(): Situation {
        return Situation(
            keyguardLocked = host.keyguardLocked,
            immersive = host.immersive,
            keyboardOpen = host.keyboardOpen,
            foregroundPackage = host.foregroundPackage,
        )
    }

    private fun placeTrigger(edge: Edge, config: TriggerConfig, screen: ScreenInfo) {
        val active = !paused && config.enabled && config.hasAction()
        if (!active) {
            removeTrigger(edge)
            return
        }
        val view = triggerStrip(edge)
        view.config = config
        view.holdDurationMs = settings.holdDurationMs.toLong()
        val params = triggerWindow(edge)
        val rect = Zones.zoneRect(edge, config, screen)
        view.zone = rect
        params.x = rect.left
        params.y = rect.top
        params.width = rect.width
        params.height = rect.height
        if (view.isAttachedToWindow) {
            windows.move(view, params)
        } else {
            windows.add(view, params)
        }
    }

    private fun triggerStrip(edge: Edge): TriggerOverlay {
        var view = triggers[edge]
        if (view == null) {
            view = TriggerOverlay(host.serviceContext)
            view.host = this
            triggers[edge] = view
        }
        return view
    }

    private fun triggerWindow(edge: Edge): WindowManager.LayoutParams {
        var params = triggerParams[edge]
        if (params == null) {
            params = windows.params()
            triggerParams[edge] = params
        }
        return params
    }

    private fun removeTrigger(edge: Edge) {
        val view = triggers[edge]
        if (view == null) {
            return
        }
        triggers.remove(edge)
        triggerParams.remove(edge)
        view.cancelGesture()
        windows.remove(view)
    }

    private fun showFeedback() {
        if (feedbackParams == null) {
            val params = windows.params()
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            params.width = WindowManager.LayoutParams.MATCH_PARENT
            params.height = WindowManager.LayoutParams.MATCH_PARENT
            if (!windows.add(feedback, params)) {
                return
            }
            feedbackParams = params
        }
        feedback.visibility = View.VISIBLE
    }

    private fun refreshLater() {
        handler.removeCallbacks(refreshSoon)
        handler.postDelayed(refreshSoon, SETTLE_DELAY_MS)
    }

    override fun isInteractive(): Boolean {
        if (paused) {
            return false
        }
        return !host.keyguardLocked
    }

    override fun onGestureStart(trigger: TriggerOverlay, downX: Float, downY: Float) {
        activeTrigger = trigger
        val rect = trigger.zone
        var x = downX
        var y = downY
        if (trigger.config.edge == Edge.Bottom) {
            y = rect.bottom.toFloat()
        }
        if (trigger.config.edge == Edge.Top) {
            y = rect.top.toFloat()
        }
        if (trigger.config.edge == Edge.Left) {
            x = rect.left.toFloat()
        }
        if (trigger.config.edge == Edge.Right) {
            x = rect.right.toFloat()
        }
        driver.begin(trigger.config, downX, downY, x, y)
    }

    override fun onGestureEvents(trigger: TriggerOverlay, events: List<GestureEvent>) {
        for (event in events) {
            Log.d(TAG, "Gesture on ${trigger.config.edge}: $event")
            driver.handle(event)
        }
    }

    override fun onGestureEnd(trigger: TriggerOverlay) {
        if (activeTrigger === trigger) {
            activeTrigger = null
        }
    }

    override fun onReflectedTouch(trigger: TriggerOverlay) {
        replay.onReflected()
    }

    private fun runAction(spec: ActionSpec) {
        if (spec.action == Action.Screenshot) {
            feedback.hide()
            handler.postDelayed(
                {
                    host.runAction(spec)
                },
                SCREENSHOT_DELAY_MS,
            )
            return
        }
        tone.pop(feedbackView())
        host.runAction(spec)
    }

    private fun handTouchToApp(x: Float, y: Float, heldMs: Long) {
        val trigger = activeTrigger
        if (trigger == null) {
            return
        }
        replay.handOver(trigger, x, y, heldMs)
    }

    private fun feedbackView(): View {
        val trigger = activeTrigger
        if (trigger != null && trigger.isAttachedToWindow) {
            return trigger
        }
        return feedback
    }

    private fun iconFor(spec: ActionSpec?): Drawable? {
        if (spec == null) {
            return null
        }
        return ActionIcons.iconFor(host.serviceContext, spec, settings.accentColor)
    }

    companion object {
        private const val TAG = "EdgeFlow"

        const val SCREENSHOT_DELAY_MS = 200L

        const val SETTLE_DELAY_MS = 60L
    }
}
