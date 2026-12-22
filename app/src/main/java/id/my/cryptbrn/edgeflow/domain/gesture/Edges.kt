package id.my.cryptbrn.edgeflow.domain.gesture

data class Edges(val top: Int = 0, val left: Int = 0, val right: Int = 0, val bottom: Int = 0) {
    fun isFullScreen(): Boolean {
        return top == 0
    }

    companion object {
        val NONE = Edges()
    }
}
