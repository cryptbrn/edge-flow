package id.my.cryptbrn.edgeflow.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import id.my.cryptbrn.edgeflow.data.local.AppIcons
import id.my.cryptbrn.edgeflow.di.ApplicationScope
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp
import id.my.cryptbrn.edgeflow.domain.repository.AppRepository
import id.my.cryptbrn.edgeflow.util.LOG_TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.text.Collator
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val icons: AppIcons,
    @ApplicationScope scope: CoroutineScope,
) : AppRepository {
    override val apps: StateFlow<List<InstalledApp>?> = flow {
        try {
            emit(load())
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Could not list the apps", e)
            emit(emptyList())
        }
    }
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    override fun iconOf(packageName: String): Bitmap? {
        return icons.bitmapOf(packageName)
    }

    private fun load(): List<InstalledApp> {
        val manager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = manager.queryIntentActivities(intent, 0)
        val byPackage = LinkedHashMap<String, InstalledApp>()
        for (info in resolved) {
            val activity = info.activityInfo
            if (activity == null || !activity.enabled || !activity.applicationInfo.enabled) {
                continue
            }
            val pkg = activity.packageName
            if (byPackage.containsKey(pkg)) {
                continue
            }
            var label = info.loadLabel(manager).toString()
            if (label.isBlank()) {
                label = pkg
            }
            byPackage[pkg] = InstalledApp(packageName = pkg, label = label, icon = icons.bitmapOf(pkg))
        }
        val collator = Collator.getInstance()
        val byLabel = Comparator<InstalledApp> { first, second ->
            collator.compare(first.label, second.label)
        }
        return byPackage.values.sortedWith(byLabel)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
