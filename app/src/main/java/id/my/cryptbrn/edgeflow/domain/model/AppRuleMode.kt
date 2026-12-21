package id.my.cryptbrn.edgeflow.domain.model

import androidx.annotation.StringRes
import id.my.cryptbrn.edgeflow.R
import kotlinx.serialization.Serializable

@Serializable
enum class AppRuleMode(@StringRes val label: Int) {
    Everywhere(R.string.app_rule_everywhere),
    PauseInList(R.string.app_rule_pause_in_list),
    OnlyInList(R.string.app_rule_only_in_list),
}
