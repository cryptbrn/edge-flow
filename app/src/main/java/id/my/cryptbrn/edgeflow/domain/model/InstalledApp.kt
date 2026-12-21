package id.my.cryptbrn.edgeflow.domain.model

import android.graphics.Bitmap

data class InstalledApp(val packageName: String, val label: String, val icon: Bitmap?) {
    fun matches(query: String): Boolean {
        if (query.isEmpty()) {
            return true
        }
        if (label.contains(query, ignoreCase = true)) {
            return true
        }
        return packageName.contains(query, ignoreCase = true)
    }
}

internal fun List<InstalledApp>.matching(query: String): List<InstalledApp> {
    val needle = query.trim()
    val found = ArrayList<InstalledApp>()
    for (app in this) {
        if (app.matches(needle)) {
            found.add(app)
        }
    }
    return found
}

internal fun List<InstalledApp>.withPackage(packageName: String): InstalledApp? {
    for (app in this) {
        if (app.packageName == packageName) {
            return app
        }
    }
    return null
}
