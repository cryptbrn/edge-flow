package id.my.cryptbrn.edgeflow.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupFiles @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun write(uri: Uri, document: String): Boolean {
        try {
            val stream = context.contentResolver.openOutputStream(uri, "wt")
            if (stream == null) {
                return false
            }
            stream.use {
                it.write(document.encodeToByteArray())
            }
            return true
        } catch (e: IOException) {
            return false
        }
    }

    fun read(uri: Uri): String? {
        try {
            val stream = context.contentResolver.openInputStream(uri)
            if (stream == null) {
                return null
            }
            return stream.bufferedReader().use {
                it.readText()
            }
        } catch (e: IOException) {
            return null
        }
    }
}
