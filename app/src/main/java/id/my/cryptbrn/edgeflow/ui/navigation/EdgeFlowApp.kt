package id.my.cryptbrn.edgeflow.ui.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.ui.about.AboutScreen
import id.my.cryptbrn.edgeflow.ui.apps.AppsScreen
import id.my.cryptbrn.edgeflow.ui.gestures.GesturesScreen
import id.my.cryptbrn.edgeflow.ui.look.LookScreen
import id.my.cryptbrn.edgeflow.ui.picker.ActionPickerScreen
import id.my.cryptbrn.edgeflow.ui.picker.AppPickerScreen
import id.my.cryptbrn.edgeflow.ui.trigger.TriggerScreen

@Composable
fun EdgeFlowApp() {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val tab = entry.shownTab()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            if (tab != null) {
                TabTopBar(onOpenAbout = {
                    navController.navigate(Screen.About)
                })
            }
        },
        bottomBar = {
            if (tab != null) {
                TabBar(
                    selected = tab,
                    onSelect = { picked ->
                        navController.openTab(picked)
                    },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Gestures,
            modifier = Modifier.padding(padding),
            enterTransition = {
                PageIn
            },
            exitTransition = {
                PageAway
            },
            popEnterTransition = {
                PageBack
            },
            popExitTransition = {
                PageOut
            },
        ) {
            tab<Screen.Gestures> {
                GesturesScreen(
                    onOpenEdge = { edge ->
                        navController.navigate(Screen.Trigger(edge))
                    },
                )
            }
            tab<Screen.Apps> {
                AppsScreen()
            }
            tab<Screen.Look> {
                LookScreen()
            }

            composable<Screen.Trigger> { trigger ->
                val edge = trigger.toRoute<Screen.Trigger>().edge
                TriggerScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onPickSlot = { zone, slot ->
                        navController.navigate(Screen.ActionPicker(edge, zone, slot))
                    },
                )
            }

            composable<Screen.ActionPicker> { picker ->
                val place = picker.toRoute<Screen.ActionPicker>()
                ActionPickerScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onChooseApp = {
                        navController.navigate(Screen.AppPicker(place.edge, place.zone, place.slot))
                    },
                    onDone = {
                        navController.leavePickers()
                    },
                )
            }

            composable<Screen.AppPicker> {
                AppPickerScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onDone = {
                        navController.leavePickers()
                    },
                )
            }

            composable<Screen.About> {
                AboutScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabTopBar(onOpenAbout: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        actions = {
            IconButton(onClick = onOpenAbout) {
                Icon(
                    painter = painterResource(R.drawable.ic_info),
                    contentDescription = stringResource(R.string.about_title),
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar {
        for (tab in Tab.entries) {
            NavigationBarItem(
                selected = tab == selected,
                onClick = {
                    onSelect(tab)
                },
                icon = {
                    Icon(painter = painterResource(tab.icon), contentDescription = null)
                },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

private inline fun <reified T : Any> NavGraphBuilder.tab(
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable<T>(
        enterTransition = {
            FadeIn
        },
        exitTransition = {
            FadeOut
        },
        popEnterTransition = {
            FadeIn
        },
        popExitTransition = {
            FadeOut
        },
        content = content,
    )
}

private fun NavBackStackEntry?.shownTab(): Tab? {
    val entry = this
    if (entry == null) {
        return null
    }
    val destination = entry.destination
    if (destination.hasRoute<Screen.Gestures>()) {
        return Tab.Gestures
    }
    if (destination.hasRoute<Screen.Apps>()) {
        return Tab.Apps
    }
    if (destination.hasRoute<Screen.Look>()) {
        return Tab.Look
    }
    return null
}

private fun NavHostController.openTab(tab: Tab) {
    navigate(tab.screen) {
        popUpTo(Screen.Gestures) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.leavePickers() {
    popBackStack<Screen.Trigger>(inclusive = false)
}

private val FadeIn = fadeIn(tween(MOVE_MS))
private val FadeOut = fadeOut(tween(MOVE_MS))
private val PageIn = slideInHorizontally(tween(MOVE_MS)) { full ->
    full
} + fadeIn(tween(MOVE_MS))
private val PageAway = slideOutHorizontally(tween(MOVE_MS)) { full ->
    -full / AWAY_SHARE
} + fadeOut(tween(MOVE_MS))
private val PageBack = slideInHorizontally(tween(MOVE_MS)) { full ->
    -full / AWAY_SHARE
} + fadeIn(tween(MOVE_MS))
private val PageOut = slideOutHorizontally(tween(MOVE_MS)) { full ->
    full
} + fadeOut(tween(MOVE_MS))

private const val MOVE_MS = 220
private const val AWAY_SHARE = 4
