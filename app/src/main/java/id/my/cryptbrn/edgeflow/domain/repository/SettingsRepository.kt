package id.my.cryptbrn.edgeflow.domain.repository

import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.Slot
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val config: Flow<AppConfig>

    suspend fun updateTrigger(edge: Edge, change: (TriggerConfig) -> TriggerConfig)

    suspend fun setAction(edge: Edge, zone: Int, slot: Slot, spec: ActionSpec)

    suspend fun updateSettings(change: (AppSettings) -> AppSettings)

    suspend fun toggleGestures(): Boolean

    suspend fun export(): String

    suspend fun restore(document: String): Boolean
}
