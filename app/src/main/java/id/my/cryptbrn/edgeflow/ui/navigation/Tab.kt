package id.my.cryptbrn.edgeflow.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R

enum class Tab(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    Gestures(R.string.tab_gestures, R.drawable.ic_action_toggle),
    Apps(R.string.tab_apps, R.drawable.ic_action_app),
    Look(R.string.tab_look, R.drawable.ic_look),
}
