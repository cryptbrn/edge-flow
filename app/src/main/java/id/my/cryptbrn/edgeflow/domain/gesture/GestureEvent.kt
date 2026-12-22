package id.my.cryptbrn.edgeflow.domain.gesture

internal sealed class GestureEvent {
    data class Progress(val depthDp: Float, val alongDp: Float) : GestureEvent()

    data class Selected(val slot: Int) : GestureEvent()

    data object Deselected : GestureEvent()

    data object Held : GestureEvent()

    data object Unheld : GestureEvent()

    data object PrimaryNow : GestureEvent()

    data object SecondaryNow : GestureEvent()

    data class Release(val slot: Int, val held: Boolean) : GestureEvent()

    data class AlongSwipe(val towardsEnd: Boolean) : GestureEvent()

    data object Cancelled : GestureEvent()

    data class Released(val moved: Boolean, val heldMs: Long) : GestureEvent()
}
