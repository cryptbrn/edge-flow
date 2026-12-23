package id.my.cryptbrn.edgeflow.data

import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object ConfigJson {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun encode(config: AppConfig): String {
        return json.encodeToString(AppConfig.serializer(), config)
    }

    fun decode(document: String): AppConfig {
        try {
            return json.decodeFromString(AppConfig.serializer(), document)
        } catch (e: SerializationException) {
            throw IllegalArgumentException("Not a backup of this app", e)
        }
    }
}
