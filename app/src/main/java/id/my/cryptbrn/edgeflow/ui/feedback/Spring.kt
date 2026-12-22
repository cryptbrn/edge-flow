package id.my.cryptbrn.edgeflow.ui.feedback

import kotlin.math.abs

internal class Spring(tension: Float, friction: Float) {
    var value = 0f
        private set
    var velocity = 0f
        private set
    var end = 0f
    var tension = tension
    var friction = friction
    private var started = false

    fun configure(tension: Float, friction: Float) {
        this.tension = tension
        this.friction = friction
    }

    fun snap(position: Float) {
        value = position
        end = position
        velocity = 0f
        started = true
    }

    fun step(seconds: Float) {
        if (!started || seconds <= 0f) {
            return
        }

        val dt = seconds / 2f
        for (index in 0 until 2) {
            val acceleration = -tension * (value - end) - friction * velocity
            velocity += acceleration * dt
            value += velocity * dt
        }
    }

    fun isAtRest(): Boolean {
        if (!started) {
            return true
        }
        if (abs(value - end) > REST_DISTANCE) {
            return false
        }
        return abs(velocity) <= REST_SPEED
    }

    companion object {
        const val BOUNCY_TENSION = 87.21f
        const val BOUNCY_FRICTION = 5.729f

        const val SETTLED_TENSION = 193.41f
        const val SETTLED_FRICTION = 26.46f

        const val SMOOTH_TENSION = 235.90f
        const val SMOOTH_FRICTION = 29.99f

        const val REST_DISTANCE = 0.5f

        const val REST_SPEED = 8f
    }
}
