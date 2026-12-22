package id.my.cryptbrn.edgeflow.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.Action
import id.my.cryptbrn.edgeflow.domain.model.ActionSpec
import id.my.cryptbrn.edgeflow.domain.model.InstalledApp
import id.my.cryptbrn.edgeflow.domain.model.withPackage

@Composable
fun actionName(spec: ActionSpec, apps: List<InstalledApp>): String {
    val name = stringResource(spec.action.label)
    if (spec.action != Action.OpenApp || spec.data.isEmpty()) {
        return name
    }

    var appName = spec.data
    val app = apps.withPackage(spec.data)
    if (app != null) {
        appName = app.label
    }
    return stringResource(R.string.action_with_app, name, appName)
}

@Composable
fun actionPainter(spec: ActionSpec, apps: List<InstalledApp>): Painter {
    val app = apps.withPackage(spec.data)
    val icon = remember(app) {
        app?.painterOf()
    }
    if (icon != null) {
        return icon
    }
    return painterResource(spec.action.icon)
}
