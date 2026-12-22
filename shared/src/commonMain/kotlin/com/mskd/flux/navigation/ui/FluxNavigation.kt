package com.mskd.flux.navigation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.mskd.flux.features.about.ui.AboutScreen
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.features.customization.domain.model.NavigationStyle
import com.mskd.flux.features.customization.ui.CustomizationScreen
import com.mskd.flux.features.gallery.ui.GalleryScreen
import com.mskd.flux.features.howTo.ui.HowToScreen
import com.mskd.flux.features.message.ui.MessageScreen
import com.mskd.flux.features.people.ui.PersonScreen
import com.mskd.flux.features.playerCustomization.ui.PlayerCustomizationScreen
import com.mskd.flux.features.privateFolder.ui.PrivateScreen
import com.mskd.flux.features.settings.ui.SettingsScreen
import com.mskd.flux.features.setup.ui.SetupScreen
import com.mskd.flux.features.show.ui.ShowScreen
import com.mskd.flux.features.sources.ui.SourcesScreen
import com.mskd.flux.features.token.ui.TokenScreen
import com.mskd.flux.features.unknown.ui.UnknownScreen
import com.mskd.flux.navigation.domain.FluxNavigator
import com.mskd.flux.navigation.domain.Route
import com.mskd.flux.navigation.domain.identifiedDestination
import com.mskd.flux.navigation.domain.navConfig
import com.mskd.flux.navigation.domain.navigateToTab
import com.mskd.flux.navigation.domain.popScreen
import com.mskd.flux.navigation.ui.navigationBar.FluxNavigationBar
import com.mskd.flux.report.CrashLogger
import com.mskd.flux.ui.LocalBottomBarPadding
import com.mskd.flux.ui.theme.LocalSystemBarsAppearance
import com.mskd.flux.ui.theme.createColorScheme
import org.koin.compose.koinInject

@Composable
fun FluxNavigation(
    startingScreen: Route,
    platformEntries: EntryProviderScope<NavKey>.(FluxNavigator) -> Unit = {},
    customization: CustomizationDataStore.State,
    effects: @Composable (FluxNavigator) -> Unit = {},
) {

    val backStack = rememberNavBackStack(navConfig, startingScreen)
    val crashLogger = koinInject<CrashLogger>()
    var transitions by remember { mutableStateOf(Transition.Forward to Transition.Backward) }

    val navigator = remember(backStack) {
        FluxNavigator(
            navigate = { route ->
                transitions = Transition.Forward to Transition.Backward
                crashLogger.addBreadcrumb(message = "navigate to $route")
                backStack.add(route)
            },
            onBack = {
                transitions = Transition.Forward to Transition.Backward
                crashLogger.addBreadcrumb(message = "pop to ${backStack.getOrNull(backStack.lastIndex - 1) as? Route}")
                backStack.popScreen()
            },
            clearAndNavigate = { route ->
                backStack.clear()
                crashLogger.addBreadcrumb(message = "clear backstack then navigate to $route")
                backStack.add(route)
            },
            replace = { route ->
                transitions = Transition.Fade to Transition.Fade
                crashLogger.addBreadcrumb(message = "replace ${backStack.lastOrNull() as? Route} by $route")
                backStack.removeLastOrNull()
                backStack.add(route)
            },
        )
    }

    effects(navigator)

    val currentRoute = backStack.lastOrNull() as? Route
    val showBottomBar = currentRoute.let {
        it is Route.Catalog || it is Route.Search || it is Route.Settings
    }
    val isSolidBottomBarVisible = showBottomBar && customization.navigationStyle == NavigationStyle.BOTTOM_BAR

    val systemBarsAppearance = LocalSystemBarsAppearance.current
    LaunchedEffect(systemBarsAppearance, isSolidBottomBarVisible) {
        systemBarsAppearance.enforceNavigationBarContrast = !isSolidBottomBarVisible
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {

            if (customization.navigationStyle != NavigationStyle.TOP_BAR) {
                AnimatedVisibility(
                    visible = showBottomBar,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    FluxNavigationBar(
                        currentTab = currentRoute,
                        onTabSelected = { target ->
                            transitions = Transition.Fade to Transition.Fade
                            backStack.navigateToTab(target)
                        },
                    )
                }
            }
        }
    ) { rootPadding ->

        CompositionLocalProvider(LocalBottomBarPadding provides rootPadding.calculateBottomPadding()) {

            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                transitionSpec = { transitions.first },
                popTransitionSpec = { transitions.second },
                predictivePopTransitionSpec = { transitions.second },
                entryProvider = entryProvider {
                    entry<Route.Setup> {
                        SetupScreen(
                            onNext = { navigator.navigate(Route.Sources(fromSetup = true)) },
                        )
                    }
                    entry<Route.Sources> { entry ->
                        SourcesScreen(
                            navigate = { route ->
                                if (route is Route.Catalog) navigator.clearAndNavigate(route)
                                else navigator.navigate(route)
                            },
                            fromSetup = entry.fromSetup,
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.Show> { entry ->
                        ShowScreen(
                            navigate = { route -> navigator.navigate(route) },
                            onBack = { navigator.onBack() },
                            onIdentified = { artworkId, type -> navigator.replace(identifiedDestination(artworkId = artworkId, type = type)) },
                            artworkId = entry.artworkId,
                            colorScheme = createColorScheme(
                                theme = customization.uiTheme,
                                color = customization.color ?: entry.rgb
                            )
                        )
                    }
                    entry<Route.UnknownArtworks> {
                        UnknownScreen(
                            navigate = { route -> navigator.navigate(route) },
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.PrivateFolder> {
                        PrivateScreen(
                            navigate = { route -> navigator.navigate(route) },
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.Person> { entry ->
                        PersonScreen(
                            person = entry.person,
                            navigate = { route -> navigator.navigate(route) },
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.Gallery> { entry ->
                        GalleryScreen(
                            artworkId = entry.artworkId,
                            contentType = entry.contentType,
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.Settings> {
                        SettingsScreen(
                            navigate = { route -> navigator.navigate(route) },
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.Customization> {
                        CustomizationScreen(
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.PlayerCustomization> {
                        PlayerCustomizationScreen(
                            onBack = { navigator.onBack() },
                        )
                    }
                    entry<Route.HowTo> {
                        HowToScreen(
                            onBack = { navigator.onBack() }
                        )
                    }
                    entry<Route.About> {
                        AboutScreen(
                            onBack = { navigator.onBack() }
                        )
                    }
                    entry<Route.Token> { entry ->
                        TokenScreen(
                            onBack = { navigator.onBack() },
                            navigate = { route ->
                                navigator.clearAndNavigate(route)
                            },
                            fromSetup = entry.fromSetup,
                            canGoBack = entry.canGoBack,
                        )
                    }
                    entry<Route.Unrestorable> {
                        // A page saved by a previous version: it leaves the back stack as soon as it is shown
                        LaunchedEffect(Unit) { navigator.onBack() }
                    }
                    entry<Route.Message> {
                        MessageScreen(
                            onBack = { navigator.onBack() }
                        )
                    }

                    platformEntries(navigator)

                },
            )

        }

    }


}