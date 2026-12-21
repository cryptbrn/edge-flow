package id.my.cryptbrn.edgeflow.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ActionSpec(val action: Action = Action.None, val data: String = "") {
    fun isSet(): Boolean {
        if (action == Action.None) {
            return false
        }
        if (action.needsApp && data.isEmpty()) {
            return false
        }
        return true
    }
}
