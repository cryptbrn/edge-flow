package id.my.cryptbrn.edgeflow.domain.rules

data class Situation(
    val keyguardLocked: Boolean = false,
    val immersive: Boolean = false,
    val keyboardOpen: Boolean = false,
        val foregroundPackage: String? = null,
)
