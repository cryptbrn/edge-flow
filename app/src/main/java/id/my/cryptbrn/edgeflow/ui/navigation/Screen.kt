package id.my.cryptbrn.edgeflow.ui.navigation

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
