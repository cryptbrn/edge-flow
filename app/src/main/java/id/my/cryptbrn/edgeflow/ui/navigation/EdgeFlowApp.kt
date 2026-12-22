package id.my.cryptbrn.edgeflow.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import id.my.cryptbrn.edgeflow.R
import id.my.cryptbrn.edgeflow.domain.model.Edge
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

    NavHost(
        navController = navController,
        startDestination = Screen.Home,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { PageIn },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { PageOut },
    ) {
        composable<Screen.Home> {
            HomeScreen(
                onOpenEdge = { edge ->
                    navController.navigate(Screen.Trigger(edge))
                },
                onOpenAbout = {
                    navController.navigate(Screen.About)
                },
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(onOpenEdge: (Edge) -> Unit, onOpenAbout: () -> Unit) {
    var tab by rememberSaveable {
        mutableStateOf(Tab.Gestures)
    }
    val tabStates = rememberSaveableStateHolder()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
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
        },
        bottomBar = {
            NavigationBar {
                for (item in Tab.entries) {
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = {
                            tab = item
                        },
                        icon = {
                            Icon(painter = painterResource(item.icon), contentDescription = null)
                        },
                        label = { Text(stringResource(item.label)) },
                    )
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val toTheRight = targetState.ordinal >= initialState.ordinal
                var inFrom = 1
                var outTo = -1
                if (!toTheRight) {
                    inFrom = -1
                    outTo = 1
                }
                slideInHorizontally(tween(MOVE_MS)) { full ->
                    full * inFrom
                } togetherWith slideOutHorizontally(tween(MOVE_MS)) { full ->
                    full * outTo / AWAY_SHARE
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
            label = "tabs",
        ) { shown ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                tabStates.SaveableStateProvider(shown.name) {
                    if (shown == Tab.Gestures) {
                        GesturesScreen(onOpenEdge = onOpenEdge)
                    }
                    if (shown == Tab.Apps) {
                        AppsScreen()
                    }
                    if (shown == Tab.Look) {
                        LookScreen()
                    }
                }
            }
        }
    }
}

private fun NavHostController.leavePickers() {
    popBackStack<Screen.Trigger>(inclusive = false)
}

private val PageIn = slideInHorizontally(tween(MOVE_MS)) { full ->
    full
}
private val PageOut = slideOutHorizontally(tween(MOVE_MS)) { full ->
    full
}

private const val MOVE_MS = 220
private const val AWAY_SHARE = 4
