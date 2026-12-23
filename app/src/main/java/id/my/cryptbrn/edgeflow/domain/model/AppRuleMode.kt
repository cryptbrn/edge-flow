package id.my.cryptbrn.edgeflow.domain.model

import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R
import kotlinx.serialization.Serializable

@Serializable
enum class AppRuleMode(
    @StringRes val label: Int,
    @StringRes val summary: Int,
) {
    Everywhere(R.string.app_rule_everywhere, R.string.app_rule_everywhere_summary),
    PauseInList(R.string.app_rule_pause_in_list, R.string.app_rule_pause_in_list_summary),
    OnlyInList(R.string.app_rule_only_in_list, R.string.app_rule_only_in_list_summary),
}
