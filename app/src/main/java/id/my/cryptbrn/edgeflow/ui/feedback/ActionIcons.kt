package id.my.cryptbrn.edgeflow.ui.feedback

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.repository.AppRepository
import id.my.cryptbrn.edgeflow.util.LOG_TAG
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActionIcons @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apps: AppRepository,
) {
    fun iconFor(spec: ActionSpec?, tint: Int): Drawable? {
        if (spec == null || !spec.isSet()) {
            return null
        }
        try {
            if (spec.action == Action.OpenApp) {
                return appIconDrawable(spec.data)
            }
            return actionIconDrawable(spec, tint)
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Could not load the icon for ${spec.action}", e)
            return null
        }
    }

    private fun actionIconDrawable(spec: ActionSpec, tint: Int): Drawable? {
        val drawable = context.getDrawable(spec.action.icon)
        if (drawable == null) {
            return null
        }
        val tinted = drawable.mutate()
        tinted.setTint(tint)
        return tinted
    }

    private fun appIconDrawable(packageName: String): Drawable? {
        val bitmap = apps.iconOf(packageName)
        if (bitmap == null) {
            return null
        }
        return BitmapDrawable(context.resources, bitmap)
    }
}
