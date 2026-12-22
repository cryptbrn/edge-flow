package id.my.cryptbrn.edgeflow.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.Edge
import id.my.cryptbrn.edgeflow.domain.model.Slot
import kotlinx.serialization.Serializable

sealed interface Screen {
    @Serializable
    data object Home : Screen

    @Serializable
    data class Trigger(val edge: Edge) : Screen

    @Serializable
    data class ActionPicker(val edge: Edge, val zone: Int, val slot: Slot) : Screen

    @Serializable
    data class AppPicker(val edge: Edge, val zone: Int, val slot: Slot) : Screen

    @Serializable
    data object About : Screen
}

enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Gestures(R.string.tab_gestures, R.drawable.ic_action_toggle),
    Apps(R.string.tab_apps, R.drawable.ic_action_app),
    Look(R.string.tab_look, R.drawable.ic_look),
}
