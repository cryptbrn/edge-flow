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
import id.my.cryptbrn.edgeflow.core.AppList
import id.my.cryptbrn.edgeflow.core.AppSettings
import id.my.cryptbrn.edgeflow.core.ConfigStore
import id.my.cryptbrn.edgeflow.core.Edge
import id.my.cryptbrn.edgeflow.core.InstalledApp
import id.my.cryptbrn.edgeflow.core.ServiceStatus
import id.my.cryptbrn.edgeflow.core.TriggerConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FluidState(context: Context) {
    private val appContext = context.applicationContext
    private val store = ConfigStore(appContext)
    private val appList = AppList(appContext)
    private val handler = Handler(Looper.getMainLooper())
    private val refreshSoon = Runnable { refresh() }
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
        appsJob?.cancel()
        appsJob = null
    }

    fun loadApps(scope: CoroutineScope? = null) {
        val owner = scope ?: CoroutineScope(Dispatchers.Main.immediate)
        appsJob?.cancel()
        appsLoading = true
        appsJob = owner.launch {
            val loaded = withContext(Dispatchers.IO) { appList.launchable() }
            apps = loaded
            appsLoading = false
        }
    }

    fun refresh() {
        triggers = store.triggers()
        settings = store.settings()
        serviceEnabled = ServiceStatus.isEnabled(appContext)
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
        handler.postDelayed(refreshSoon, 150)
    }

    companion object {
        const val ENABLED_SERVICES = "enabled_accessibility_services"
    }
}
