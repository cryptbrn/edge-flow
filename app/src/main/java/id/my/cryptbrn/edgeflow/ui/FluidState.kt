package id.my.cryptbrn.edgeflow.ui

import android.content.Context
import android.content.SharedPreferences
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.my.cryptbrn.edgeflow.core.apps.AppList
import id.my.cryptbrn.edgeflow.core.config.ConfigStore
import id.my.cryptbrn.edgeflow.core.gesture.usesGestureNavigation
import id.my.cryptbrn.edgeflow.core.model.AppSettings
import id.my.cryptbrn.edgeflow.core.model.Edge
import id.my.cryptbrn.edgeflow.core.model.InstalledApp
import id.my.cryptbrn.edgeflow.core.model.TriggerConfig
import id.my.cryptbrn.edgeflow.core.service.ServiceStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FluidState(context: Context) {
    private val appContext = context.applicationContext
    private val store = ConfigStore(appContext)
    private val appList = AppList(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private val refreshSoon = Runnable {
        refresh()
    }
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            refreshLater()
        }
    }
    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        refreshLater()
    }
    private var observing = false
    private var appsJob: Job? = null

    var triggers by mutableStateOf<Map<Edge, TriggerConfig>>(emptyMap())
        private set
    var settings by mutableStateOf(AppSettings())
        private set

    var serviceEnabled by mutableStateOf(false)
        private set
    var apps by mutableStateOf<List<InstalledApp>>(emptyList())
        private set
    var appsLoading by mutableStateOf(false)
        private set

    var gestureNavigation by mutableStateOf(false)
        private set

    fun start() {
        if (observing) {
            return
        }
        observing = true
        val setting = Settings.Secure.getUriFor(ENABLED_SERVICES)
        appContext.contentResolver.registerContentObserver(setting, false, observer)
        store.addListener(prefsListener)
        refresh()
        loadApps()
    }

    fun stop() {
        if (!observing) {
            return
        }
        observing = false
        appContext.contentResolver.unregisterContentObserver(observer)
        store.removeListener(prefsListener)
        handler.removeCallbacks(refreshSoon)
        val job = appsJob
        if (job != null) {
            job.cancel()
            appsJob = null
        }
    }

    fun loadApps() {
        val job = appsJob
        if (job != null) {
            job.cancel()
        }
        appsLoading = true
        appsJob = scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                appList.launchable()
            }
            apps = loaded
            appsLoading = false
        }
    }

    fun refresh() {
        triggers = store.triggers()
        settings = store.settings()
        serviceEnabled = ServiceStatus.isEnabled(appContext)
        gestureNavigation = appContext.usesGestureNavigation()
    }

    fun save(trigger: TriggerConfig) {
        store.save(trigger)
        refresh()
    }

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        store.updateSettings(change)
        refresh()
    }

    fun appLabel(packageName: String): String {
        for (app in apps) {
            if (app.packageName == packageName) {
                return app.label
            }
        }
        return packageName
    }

    private fun refreshLater() {
        handler.removeCallbacks(refreshSoon)
        handler.postDelayed(refreshSoon, REFRESH_DELAY_MS)
    }

    companion object {
        const val ENABLED_SERVICES = "enabled_accessibility_services"
        private const val REFRESH_DELAY_MS = 150L
    }
}
