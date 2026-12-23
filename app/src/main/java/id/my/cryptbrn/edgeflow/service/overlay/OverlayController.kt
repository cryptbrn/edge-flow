package id.my.cryptbrn.edgeflow.service.overlay

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.WindowManager
import id.my.cryptbrn.edgeflow.LOG_TAG
import id.my.cryptbrn.edgeflow.domain.gesture.GestureEvent
import id.my.cryptbrn.edgeflow.domain.gesture.ScreenInfo
import id.my.cryptbrn.edgeflow.domain.gesture.Zones
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.model.AnimationStyle
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository
import id.my.cryptbrn.edgeflow.domain.rules.Situation
import id.my.cryptbrn.edgeflow.domain.rules.isPaused
import id.my.cryptbrn.edgeflow.ui.feedback.ActionIcons
import id.my.cryptbrn.edgeflow.ui.feedback.FeedbackView
import id.my.cryptbrn.edgeflow.ui.feedback.GestureDriver

internal class OverlayController(
    private val host: OverlayHost,
    private val icons: ActionIcons,
    private val systemState: SystemStateRepository,
) : TriggerOverlay.Host {
    private val windows = OverlayWindows(host.serviceContext)
    private val tone = GestureTone(host.serviceContext)
    private val feedback = FeedbackView(host.serviceContext)
    private val driver = GestureDriver(
        feedback = feedback,
        animationOn = { config.settings.animation != AnimationStyle.None },
        iconFor = { spec ->
            icons.iconFor(spec, config.settings.accentColor)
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
    private val probe =
        ScreenProbe(host.serviceContext, windows, { systemState.isGestureNavigation() }) {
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

    private var config: AppConfig = AppConfig()
    private var ready = false
    private var paused = true
    private var keyguardLocked = true
    private var foregroundPackage: String? = null
    private var activeTrigger: TriggerOverlay? = null
    private var feedbackParams: WindowManager.LayoutParams? = null

    init {
        feedback.onShow = {
            showFeedback()
        }
        feedback.onIdle = {
            feedback.visibility = View.GONE
        }
    }

    fun start() {
        windows.watchDisplay {
            relayout()
        }
        probe.start()
        refresh()
    }

    fun stop() {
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
        tone.release()
    }

    fun applyConfig(config: AppConfig) {
        this.config = config
        ready = true
        scheduleRefresh()
    }

    fun onForegroundApp(packageName: String?) {
        if (foregroundPackage == packageName) {
            return
        }
        foregroundPackage = packageName
        scheduleRefresh()
    }

    fun onKeyguard(locked: Boolean) {
        keyguardLocked = locked
        scheduleRefresh()
    }

    fun onScreenOn(on: Boolean) {
        probe.setScreenOn(on)
    }

    fun relayout() {
        scheduleRefresh()
    }

    private fun scheduleRefresh() {
        handler.removeCallbacks(refreshNow)
        handler.post(refreshNow)
    }

    private fun refresh() {
        val settings = config.settings
        tone.configure(settings)
        feedback.configure(settings)
        paused = !ready || isPaused(settings, situation())
        val screen = probe.screen()
        for (edge in Edge.entries) {
            placeTrigger(edge, config.trigger(edge), screen)
        }
        if (paused) {
            driver.abort()
        }
        Log.d(
            LOG_TAG,
            "Refresh: paused=$paused screen=${screen.width}x${screen.height} " +
                "keyboardTop=${screen.keyboardTop} strips=${triggers.keys}",
        )
    }

    private fun situation(): Situation {
        return Situation(
            keyguardLocked = keyguardLocked,
            immersive = probe.isFullScreen(),
            keyboardOpen = probe.isKeyboardOpen(),
            foregroundPackage = foregroundPackage,
        )
    }

    private fun placeTrigger(edge: Edge, trigger: TriggerConfig, screen: ScreenInfo) {
        val active = ready && !paused && trigger.enabled && trigger.hasAction()
        if (!active) {
            removeTrigger(edge)
            return
        }
        val view = triggerStrip(edge)
        view.config = trigger
        view.holdDurationMs = config.settings.holdDurationMs.toLong()
        val params = triggerWindow(edge)
        val rect = Zones.zoneRect(edge, trigger, screen)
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
        return !keyguardLocked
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
            Log.d(LOG_TAG, "Gesture on ${trigger.config.edge}: $event")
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

    private companion object {
        const val SCREENSHOT_DELAY_MS = 200L

        const val SETTLE_DELAY_MS = 60L
    }
}
