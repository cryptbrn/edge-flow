package id.my.cryptbrn.edgeflow.domain.rules

internal class AppHistory {
    private var current: String? = null
    private var previous: String? = null

    fun previous(): String? {
        return previous
    }

    fun push(pkg: String) {
        if (pkg == current) {
            return
        }
        previous = current
        current = pkg
    }
}
