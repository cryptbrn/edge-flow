package id.my.cryptbrn.edgeflow.domain.model

import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R
import kotlinx.serialization.Serializable

@Serializable
enum class Edge(
    @StringRes val label: Int,
    @StringRes val alongStart: Int,
    @StringRes val alongEnd: Int,
    @StringRes val alongStartHint: Int,
    @StringRes val alongEndHint: Int,
) {
    Bottom(
        R.string.edge_bottom,
        R.string.swipe_left,
        R.string.swipe_right,
        R.string.along_summary_left,
        R.string.along_summary_right,
    ),

    Left(
        R.string.edge_left,
        R.string.swipe_up,
        R.string.swipe_down,
        R.string.along_summary_up,
        R.string.along_summary_down,
    ),

    Right(
        R.string.edge_right,
        R.string.swipe_up,
        R.string.swipe_down,
        R.string.along_summary_up,
        R.string.along_summary_down,
    ),

    Top(
        R.string.edge_top,
        R.string.swipe_left,
        R.string.swipe_right,
        R.string.along_summary_left,
        R.string.along_summary_right,
    ),
    ;

    fun isHorizontal(): Boolean {
        if (this == Bottom) {
            return true
        }
        return this == Top
    }
}
