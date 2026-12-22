package id.my.cryptbrn.edgeflow.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Segment(
        val quick: ActionSpec = ActionSpec(),

        val hold: ActionSpec = ActionSpec(),
) {
    fun hasAction(): Boolean {
        if (quick.isSet()) {
            return true
        }
        return hold.isSet()
    }
}
