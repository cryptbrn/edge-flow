package id.my.cryptbrn.edgeflow.core.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import id.my.cryptbrn.edgeflow.core.model.Action
import id.my.cryptbrn.edgeflow.core.model.ActionSpec

internal object ActionIcons {
    private val appIcons = HashMap<String, Bitmap>()

    fun iconFor(context: Context, spec: ActionSpec, tint: Int): Drawable? {
        if (!spec.isSet()) {
            return null
        }
        try {
            if (spec.action == Action.OpenApp) {
                return appIconDrawable(context, spec.data)
            }
            return actionIconDrawable(context, spec, tint)
        } catch (e: Exception) {
            Log.w(TAG, "Could not load the icon for ${spec.action}", e)
            return null
        }
    }

    private fun actionIconDrawable(context: Context, spec: ActionSpec, tint: Int): Drawable? {
        val drawable = context.getDrawable(spec.action.icon)
        if (drawable == null) {
            return null
        }
        val tinted = drawable.mutate()
        tinted.setTint(tint)
        return tinted
    }

    private fun appIconDrawable(context: Context, packageName: String): Drawable? {
        val bitmap = appBitmap(context, packageName)
        if (bitmap == null) {
            return null
        }
        return BitmapDrawable(context.resources, bitmap)
    }

    private fun appBitmap(context: Context, packageName: String): Bitmap? {
        val cached = appIcons[packageName]
        if (cached != null) {
            return cached
        }
        val size = context.resources.getDimensionPixelSize(android.R.dimen.app_icon_size)
        val drawable = context.packageManager.getApplicationIcon(packageName)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        appIcons[packageName] = bitmap
        return bitmap
    }

    private const val TAG = "EdgeFlow"
}
