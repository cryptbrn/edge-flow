package id.my.cryptbrn.edgeflow.data.repository

import androidx.datastore.core.DataStore
import id.my.cryptbrn.edgeflow.data.ConfigJson
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import id.my.cryptbrn.edgeflow.domain.model.AppSettings
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.Slot
import id.my.cryptbrn.edgeflow.domain.model.TriggerConfig
import id.my.cryptbrn.edgeflow.domain.model.withAction
import id.my.cryptbrn.edgeflow.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val store: DataStore<AppConfig>,
) : SettingsRepository {
    override val config: Flow<AppConfig> = store.data

    override suspend fun updateTrigger(edge: Edge, change: (TriggerConfig) -> TriggerConfig) {
        store.updateData { current ->
            current.copy(triggers = current.triggers + (edge to change(current.trigger(edge))))
        }
    }

    override suspend fun setAction(edge: Edge, zone: Int, slot: Slot, spec: ActionSpec) {
        store.updateData { current ->
            current.copy(
                triggers =
                    current.triggers + (edge to current.trigger(edge).withAction(zone, slot, spec)),
            )
        }
    }

    override suspend fun updateSettings(change: (AppSettings) -> AppSettings) {
        store.updateData { current ->
            current.copy(settings = change(current.settings))
        }
    }

    override suspend fun export(): String {
        val config = config.first()
        return ConfigJson.encode(config)
    }

    override suspend fun restore(document: String): Boolean {
        var restored = AppConfig()
        try {
            restored = ConfigJson.decode(document)
        } catch (e: IllegalArgumentException) {
            return false
        }
        store.updateData {
            restored
        }
        return true
    }

    override suspend fun toggleGestures(): Boolean {
        val updated = store.updateData { current ->
            current.copy(settings = current.settings.copy(enabled = !current.settings.enabled))
        }
        return updated.settings.enabled
    }
}
