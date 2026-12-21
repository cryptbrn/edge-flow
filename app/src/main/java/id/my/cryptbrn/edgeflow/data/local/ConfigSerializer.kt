package id.my.cryptbrn.edgeflow.data.local

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

internal object ConfigSerializer : Serializer<AppConfig> {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    override val defaultValue: AppConfig = AppConfig()

    override suspend fun readFrom(input: InputStream): AppConfig {
        val text = input.readBytes().decodeToString()
        try {
            return json.decodeFromString(deserializer = AppConfig.serializer(), string = text)
        } catch (e: SerializationException) {
            throw CorruptionException("Could not read the settings", e)
        }
    }

    override suspend fun writeTo(t: AppConfig, output: OutputStream) {
        withContext(Dispatchers.IO) {
            val text = json.encodeToString(serializer = AppConfig.serializer(), value = t)
            output.write(text.encodeToByteArray())
        }
    }
}
