package id.my.cryptbrn.edgeflow.data.repository

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import dagger.hilt.android.qualifiers.ApplicationContext
import id.my.cryptbrn.edgeflow.di.GestureServiceComponent
import id.my.cryptbrn.edgeflow.domain.repository.SystemStateRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

@Singleton
class SystemStateRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    @GestureServiceComponent private val service: ComponentName,
) : SystemStateRepository {
    override val serviceEnabled: Flow<Boolean> =
        observeSetting(Settings.Secure.getUriFor(ENABLED_SERVICES)) {
            isServiceEnabled()
        }

    override fun isServiceEnabled(): Boolean {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        if (manager == null) {
            return false
        }
        val enabled = manager.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK,
        )
        for (info in enabled) {
            val resolved = info.resolveInfo
            if (resolved == null || resolved.serviceInfo == null) {
                continue
            }
            val found = ComponentName(resolved.serviceInfo.packageName, resolved.serviceInfo.name)
            if (found == service) {
                return true
            }
        }
        return false
    }

    override fun isGestureNavigation(): Boolean {
        val mode = Settings.Secure.getInt(
            context.contentResolver,
            NAVIGATION_MODE,
            NAVIGATION_GESTURES,
        )
        return mode == NAVIGATION_GESTURES
    }

    override fun serviceSettingsIntents(): List<Intent> {
        val intents = ArrayList<Intent>()
        val details = Intent(DETAILS_ACTION)
        details.putExtra(COMPONENT_EXTRA, service.flattenToString())
        if (mayStart(details)) {
            intents.add(details)
        }
        intents.add(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        return intents
    }

    @Suppress("DEPRECATION")
    private fun mayStart(intent: Intent): Boolean {
        val resolved = intent.resolveActivity(context.packageManager)
        if (resolved == null) {
            return false
        }
        val info = context.packageManager.getActivityInfo(resolved, 0)
        val needed = info.permission
        if (needed == null || needed.isEmpty()) {
            return true
        }
        return context.checkPermission(needed, Process.myPid(), Process.myUid()) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun observeSetting(uri: Uri, read: () -> Boolean): Flow<Boolean> {
        return callbackFlow {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    trySend(read())
                }
            }
            context.contentResolver.registerContentObserver(uri, false, observer)
            trySend(read())
            awaitClose {
                context.contentResolver.unregisterContentObserver(observer)
            }
        }
    }

    private companion object {
        private const val ENABLED_SERVICES = "enabled_accessibility_services"
        private const val NAVIGATION_MODE = "navigation_mode"
        private const val NAVIGATION_GESTURES = 2
        private const val DETAILS_ACTION = "android.settings.ACCESSIBILITY_DETAILS_SETTINGS"
        private const val COMPONENT_EXTRA = "android.intent.extra.COMPONENT_NAME"
    }
}
