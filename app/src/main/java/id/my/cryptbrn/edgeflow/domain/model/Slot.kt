package id.my.cryptbrn.edgeflow.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Slot {
        Quick,

        Hold,

        SwipeStart,

        SwipeEnd,
}
