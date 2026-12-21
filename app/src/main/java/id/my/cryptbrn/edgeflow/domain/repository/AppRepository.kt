package id.my.cryptbrn.edgeflow.domain.repository

import android.graphics.Bitmap
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp
import kotlinx.coroutines.flow.Flow

interface AppRepository {
    val apps: Flow<List<InstalledApp>?>

    fun iconOf(packageName: String): Bitmap?
}
