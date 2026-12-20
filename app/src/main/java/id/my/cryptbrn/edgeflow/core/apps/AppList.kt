package id.my.cryptbrn.edgeflow.core.apps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.core.model.InstalledApp
import java.text.Collator

data class InstalledApp(val packageName: String, val label: String, val icon: Bitmap?)

class AppList(context: Context) {
    private val appContext = context.applicationContext
    private val collator = Collator.getInstance()
    private val byLabel = Comparator<InstalledApp> { first, second ->
        collator.compare(first.label, second.label)
    }

    fun launchable(query: String = ""): List<InstalledApp> {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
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
            var label = pkg
            val loaded = info.loadLabel(pm).toString()
            if (loaded.isNotBlank()) {
                label = loaded
            }
            byPackage[pkg] = InstalledApp(pkg, label, iconOf(info.loadIcon(pm)))
        }
        val apps = byPackage.values.toList()
        val needle = query.trim()
        val filtered = ArrayList<InstalledApp>()
        for (app in apps) {
            if (needle.isEmpty() || app.label.contains(needle, ignoreCase = true)
                || app.packageName.contains(needle, ignoreCase = true)
            ) {
                filtered.add(app)
            }
        }
        return filtered.sortedWith(byLabel)
    }

    private fun iconOf(drawable: Drawable?): Bitmap? {
        if (drawable == null) {
            return null
        }
        val size = appContext.resources.getDimensionPixelSize(android.R.dimen.app_icon_size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        try {
            drawable.draw(canvas)
        } catch (e: Exception) {
            return null
        }
        return bitmap
    }
}
