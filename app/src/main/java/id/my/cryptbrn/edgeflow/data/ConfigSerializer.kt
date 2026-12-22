package id.my.cryptbrn.edgeflow.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import id.my.cryptbrn.edgeflow.domain.model.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

internal object ConfigSerializer : Serializer<AppConfig> {
    override val defaultValue: AppConfig = AppConfig()

    override suspend fun readFrom(input: InputStream): AppConfig {
        val document = input.readBytes().decodeToString()
        try {
            return ConfigJson.decode(document)
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("Could not read the settings", e)
        }
    }

    override suspend fun writeTo(t: AppConfig, output: OutputStream) {
        withContext(Dispatchers.IO) {
            output.write(ConfigJson.encode(t).encodeToByteArray())
        }
    }
}
