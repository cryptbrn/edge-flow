package id.my.cryptbrn.edgeflow.domain.model

import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R
import kotlinx.serialization.Serializable

@Serializable
enum class VibrationMode(
    @StringRes val label: Int,
) {
    Off(R.string.vibration_off),

    Haptic(R.string.vibration_haptic),
    Strong(R.string.vibration_strong),
}
