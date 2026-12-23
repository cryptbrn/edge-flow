package id.my.cryptbrn.edgeflow.domain.model

import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R
import kotlinx.serialization.Serializable

@Serializable
enum class AnimationStyle(
    @StringRes val label: Int,
) {
    Fluid(R.string.animation_fluid),
    Teardrop(R.string.animation_teardrop),
    Bubble(R.string.animation_bubble),
    Icon(R.string.animation_icon),
    None(R.string.animation_none),
}
