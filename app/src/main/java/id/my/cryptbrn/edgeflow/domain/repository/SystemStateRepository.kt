package id.my.cryptbrn.edgeflow.domain.repository

import android.content.Intent
import kotlinx.coroutines.flow.Flow

interface SystemStateRepository {
    fun isServiceEnabled(): Boolean

    val serviceEnabled: Flow<Boolean>

    fun isGestureNavigation(): Boolean

    fun serviceSettingsIntents(): List<Intent>
}
