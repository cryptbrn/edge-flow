package id.my.cryptbrn.edgeflow.ui.feedback

import android.os.SystemClock
import android.view.View
import id.my.cryptbrn.edgeflow.domain.gesture.GestureEngine
import id.my.cryptbrn.edgeflow.domain.gesture.GestureEvent

internal class GestureTimer(
    private val view: View,
    private val onEvents: (List<GestureEvent>) -> Unit,
) {
    private var engine: GestureEngine? = null
    private val check = Runnable {
        val current = engine
        if (current != null && current.isTracking()) {
            onEvents(current.check(SystemClock.uptimeMillis()))
        }
    }

    fun follow(engine: GestureEngine) {
        this.engine = engine
        view.removeCallbacks(check)
        val at = engine.checkAt()
        if (at == GestureEngine.NO_TIME) {
            return
        }
        var delay = at - SystemClock.uptimeMillis()
        if (delay < 0L) {
            delay = 0L
        }
        view.postDelayed(check, delay)
    }

    fun stop() {
        view.removeCallbacks(check)
        engine = null
    }
}
