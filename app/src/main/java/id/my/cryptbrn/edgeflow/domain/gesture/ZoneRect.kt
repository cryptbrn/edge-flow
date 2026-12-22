package id.my.cryptbrn.edgeflow.domain.gesture

data class ZoneRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int
        get() {
            return right - left
        }

    val height: Int
        get() {
            return bottom - top
        }
}
