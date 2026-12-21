package id.my.cryptbrn.edgeflow.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import id.my.cryptbrn.edgeflow.util.LOG_TAG
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppIcons @Inject constructor(@ApplicationContext private val context: Context) {
    private val size = context.resources.getDimensionPixelSize(android.R.dimen.app_icon_size)
    private val cache = HashMap<String, Bitmap>()

    @Synchronized
    fun bitmapOf(packageName: String): Bitmap? {
        val cached = cache[packageName]
        if (cached != null) {
            return cached
        }
        val drawn = draw(packageName)
        if (drawn != null) {
            cache[packageName] = drawn
        }
        return drawn
    }

    private fun draw(packageName: String): Bitmap? {
        try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            return bitmap
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Could not draw the icon of $packageName", e)
            return null
        }
    }
}
