package id.my.cryptbrn.edgeflow.core

import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Choreographer
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager

internal class OverlayController(private val service: GestureService) : TriggerOverlay.Host {
    private val appContext: Context = service.applicationContext
    private val windowManager = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val store: ConfigStore = service.store
    private val tone = GestureTone(service)
    private val feedback = FeedbackView(service)

    private val driver = GestureDriver(
        feedback = feedback,
        animationOn = { settings.animation != AnimationStyle.None },
        iconFor = { spec -> iconFor(spec) },
        onTick = { tone.tick(feedbackView()) },
        onAction = { spec -> runAction(spec) },
        onUnusedTouch = { x, y, heldMs ->
            activeTrigger?.let { trigger -> passThrough(trigger, x, y, heldMs) }
        },
    )

    private val triggers = HashMap<Edge, TriggerOverlay>()
    private val triggerParams = HashMap<Edge, WindowManager.LayoutParams>()
    private val appIcons = HashMap<String, Bitmap>()
    private var probe: View? = null
    private var feedbackParams: WindowManager.LayoutParams? = null
    private var activeTrigger: TriggerOverlay? = null

    private val handler = Handler(Looper.getMainLooper())
    private val refreshNow = Runnable { refresh() }
    private val refreshLater = Runnable { refresh() }

    private var screen = ScreenInfo(1, 1, 1f)
    private var settings: AppSettings = AppSettings()
    private var paused = true
    private var passingThrough = false
    private val density: Float
        get() {
            return service.resources.displayMetrics.density
        }

    fun start() {
        feedback.onShow = {
            showFeedback()
        }
        feedback.onIdle = {
            feedback.visibility = View.GONE
        }
        readScreen()
        ensureProbe()
        refresh()
    }

    fun stop() {
        handler.removeCallbacks(refreshNow)
        handler.removeCallbacks(refreshLater)
        driver.abort()
        if (feedbackParams != null) {
            remove(feedback)
            feedbackParams = null
        }
        for (view in triggers.values) {
            remove(view)
        }
        triggers.clear()
        triggerParams.clear()
        passingThrough = false
        activeTrigger = null
        probe?.let { remove(it) }
        probe = null
    }

    fun scheduleRefresh() {
        handler.removeCallbacks(refreshNow)
        handler.post(refreshNow)
    }

    fun refresh() {
        readScreen()
        settings = store.settings()
        tone.configure(settings)
        feedback.configure(settings)

        val situation = Situation(
            keyguardLocked = service.keyguardLocked,
            immersive = service.immersive,
            keyboardOpen = service.keyboardOpen,
            foregroundPackage = service.foregroundPackage,
        )
        val rules = PauseRules(
            onLockScreen = settings.pauseOnLockScreen,
            inImmersiveMode = settings.pauseInImmersiveMode,
            withKeyboard = settings.pauseWithKeyboard,
            appRuleMode = settings.appRuleMode,
            listedApps = settings.listedApps,
        )
        paused = isPaused(rules, situation, settings.enabled)

        val configs = store.triggers()
        for (edge in Edge.entries) {
            val config = configs.getValue(edge)
            val active = !paused && config.enabled && config.hasAction()
            if (!active) {
                triggers.remove(edge)?.let { view ->
                    view.cancelGesture()
                    remove(view)
                }
                triggerParams.remove(edge)
                continue
            }
            val view = triggers.getOrPut(edge) {
                TriggerOverlay(service).also { created -> created.host = this }
            }
            view.config = config
            view.holdDurationMs = settings.holdDurationMs.toLong()
            val params = triggerParams.getOrPut(edge) { overlayParams() }
            val rect = Zones.zoneRect(edge, config, screen)
            view.zone = rect
            place(params, rect)
            if (view.isAttachedToWindow) {
                move(view, params)
            } else {
                add(view, params)
            }
        }
        if (paused) {
            driver.abort()
        }
        Log.d(
            TAG,
            "Refresh: paused=$paused screen=${screen.width}x${screen.height} insets=${screen.insetTop}/" +
                "${screen.insetBottom}/${screen.insetLeft}/${screen.insetRight} keyboardTop=${screen.keyboardTop} " +
                "strips=${triggers.keys}",
        )
    }

    override fun isInteractive(): Boolean {
        return !paused && !service.keyguardLocked
    }

    override fun onGestureStart(trigger: TriggerOverlay, downX: Float, downY: Float) {
        activeTrigger = trigger
        val config = trigger.config
        val rect = trigger.zone
        var x = downX
        var y = downY
        if (config.edge == Edge.Bottom) {
            y = rect.bottom.toFloat()
        }
        if (config.edge == Edge.Top) {
            y = rect.top.toFloat()
        }
        if (config.edge == Edge.Left) {
            x = rect.left.toFloat()
        }
        if (config.edge == Edge.Right) {
            x = rect.right.toFloat()
        }
        driver.begin(config, downX, downY, x, y)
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

    private fun runAction(spec: ActionSpec) {
        if (spec.action == Action.Screenshot) {
            feedback.hide()
            handler.postDelayed({ service.runAction(spec) }, SCREENSHOT_DELAY_MS)
            return
        }
        tone.pop(feedbackView())
        service.runAction(spec)
    }

    private fun feedbackView(): View {
        val trigger = activeTrigger
        if (trigger != null && trigger.isAttachedToWindow) {
            return trigger
        }
        return feedback
    }

    private fun passThrough(trigger: TriggerOverlay, x: Float, y: Float, heldMs: Long) {
        if (passingThrough || !trigger.isAttachedToWindow) {
            return
        }
        passingThrough = true
        trigger.passingThrough = true
        setTouchable(trigger, false)
        val choreographer = Choreographer.getInstance()
        choreographer.postFrameCallback {
            choreographer.postFrameCallback {
                replay(trigger, x, y, heldMs)
            }
        }
    }

    private fun replay(trigger: TriggerOverlay, x: Float, y: Float, heldMs: Long) {
        if (!trigger.isAttachedToWindow) {
            endPassThrough(trigger)
            return
        }
        val path = Path()
        path.moveTo(x, y)
        val duration = heldMs.coerceIn(10L, 1500L)
        val stroke = GestureDescription.StrokeDescription(path, 0L, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        var accepted = false
        try {
            accepted = service.dispatchGesture(
                gesture,
                object : android.accessibilityservice.AccessibilityService.GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription) {
                        endPassThrough(trigger)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription) {
                        endPassThrough(trigger)
                    }
                },
                null,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not hand the touch to the app below", e)
        }
        if (!accepted) {
            endPassThrough(trigger)
            return
        }
        handler.postDelayed({ endPassThrough(trigger) }, duration + 400L)
    }

    private fun endPassThrough(trigger: TriggerOverlay) {
        if (!passingThrough) {
            return
        }
        passingThrough = false
        trigger.passingThrough = false
        if (trigger.isAttachedToWindow) {
            setTouchable(trigger, true)
        }
    }

    private fun setTouchable(trigger: TriggerOverlay, touchable: Boolean) {
        val params = triggerParams[trigger.config.edge]
        if (params == null) {
            return
        }
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        if (touchable) {
            params.flags = params.flags and flag.inv()
        } else {
            params.flags = params.flags or flag
        }
        move(trigger, params)
    }

    private fun showFeedback() {
        if (feedbackParams == null) {
            val params = overlayParams()
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            params.width = WindowManager.LayoutParams.MATCH_PARENT
            params.height = WindowManager.LayoutParams.MATCH_PARENT
            if (!add(feedback, params)) {
                return
            }
            feedbackParams = params
        }
        feedback.visibility = View.VISIBLE
    }

    private fun iconFor(spec: ActionSpec?): Drawable? {
        if (spec == null || !spec.isSet()) {
            return null
        }
        val tint = settings.accentColor
        try {
            if (spec.action == Action.OpenApp) {
                val bitmap = appIcon(spec.data)
                if (bitmap == null) {
                    return null
                }
                return BitmapDrawable(appContext.resources, bitmap)
            }
            val drawable = appContext.getDrawable(spec.action.icon)?.mutate()
            drawable?.setTint(tint)
            return drawable
        } catch (e: Exception) {
            Log.w(TAG, "Could not load the icon for ${spec.action}", e)
            return null
        }
    }

    private fun appIcon(pkg: String): Bitmap? {
        appIcons[pkg]?.let { return it }
        val size = appContext.resources.getDimensionPixelSize(android.R.dimen.app_icon_size)
        val drawable = appContext.packageManager.getApplicationIcon(pkg)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        appIcons[pkg] = bitmap
        return bitmap
    }

    private fun ensureProbe() {
        if (probe != null) {
            return
        }
        val view = View(service)
        view.setOnApplyWindowInsetsListener { _, insets ->
            onInsets(insets)
            insets
        }
        val params = overlayParams()
        params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        params.width = 1
        params.height = 1
        if (add(view, params)) {
            probe = view
        }
    }

    @Suppress("DEPRECATION")
    private fun onInsets(insets: WindowInsets) {
        val width = screen.width
        val height = screen.height
        var top = 0
        var bottom = 0
        var left = 0
        var right = 0
        var keyboardTop = height
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            top = bars.top
            bottom = bars.bottom
            left = bars.left
            right = bars.right
            service.immersive = !insets.isVisible(WindowInsets.Type.systemBars())
            service.keyboardOpen = insets.isVisible(WindowInsets.Type.ime())
            if (service.keyboardOpen) {
                keyboardTop = height - insets.getInsets(WindowInsets.Type.ime()).bottom
            }
        } else {
            top = insets.systemWindowInsetTop
            left = insets.systemWindowInsetLeft
            right = insets.systemWindowInsetRight
            bottom = insets.stableInsetBottom
            service.keyboardOpen = insets.systemWindowInsetBottom > bottom
            service.immersive = insets.systemWindowInsetTop == 0 && insets.stableInsetTop > 0
            if (service.keyboardOpen) {
                keyboardTop = height - insets.systemWindowInsetBottom
            }
        }
        screen = ScreenInfo(width, height, density, top, bottom, left, right, keyboardTop)
        handler.removeCallbacks(refreshLater)
        handler.postDelayed(refreshLater, 60L)
    }

    private fun readScreen() {
        val metrics = service.resources.displayMetrics
        var width = metrics.widthPixels
        var height = metrics.heightPixels
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            width = bounds.width()
            height = bounds.height()
        } else {
            val real = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(real)
            width = real.widthPixels
            height = real.heightPixels
        }
        val previous = screen
        screen = ScreenInfo(
            width = width,
            height = height,
            density = metrics.density,
            insetTop = previous.insetTop,
            insetBottom = previous.insetBottom,
            insetLeft = previous.insetLeft,
            insetRight = previous.insetRight,
            keyboardTop = previous.keyboardTop.coerceAtMost(height),
        )
    }

    @SuppressLint("RtlHardcoded")
    private fun overlayParams(): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_SPLIT_TOUCH
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        )
        params.gravity = Gravity.LEFT or Gravity.TOP
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        params.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            params.setFitInsetsTypes(0)
        }
        return params
    }

    private fun place(params: WindowManager.LayoutParams, rect: ZoneRect) {
        params.x = rect.left
        params.y = rect.top
        params.width = rect.width
        params.height = rect.height
    }

    private fun add(view: View, params: WindowManager.LayoutParams): Boolean {
        try {
            windowManager.addView(view, params)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Could not add a window", e)
            return false
        }
    }

    private fun move(view: View, params: WindowManager.LayoutParams) {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: IllegalArgumentException) {
        }
    }

    private fun remove(view: View) {
        try {
            windowManager.removeViewImmediate(view)
        } catch (e: IllegalArgumentException) {
        }
    }

    companion object {
        private const val TAG = "EdgeFlow"
        const val SCREENSHOT_DELAY_MS = 200L
    }
}
