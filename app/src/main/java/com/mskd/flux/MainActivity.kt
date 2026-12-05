package com.mskd.flux

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import com.mskd.flux.app.AppViewModel
import com.mskd.flux.external.AndroidExternalPlayerAdapter
import com.mskd.flux.external.ExternalPlayerResult
import com.mskd.flux.features.connectivity.domain.ConnectivityRepository
import com.mskd.flux.features.player.domain.model.PlayerParams
import com.mskd.flux.features.player.domain.playback.PlaybackLaunch
import com.mskd.flux.navigation.domain.Route
import com.mskd.flux.navigation.domain.identifiedDestination
import com.mskd.flux.navigation.ui.FluxNavigation
import com.mskd.flux.screens.catalog.CatalogScreen
import com.mskd.flux.screens.movie.MovieScreen
import com.mskd.flux.screens.player.PlayerScreen
import com.mskd.flux.screens.search.SearchScreen
import com.mskd.flux.screens.season.SeasonScreen
import com.mskd.flux.screens.unknown.UnknownScreen
import com.mskd.flux.system.AndroidFolderPicker
import com.mskd.flux.system.AndroidPermissionsManager
import com.mskd.flux.ui.UiCommon
import com.mskd.flux.ui.theme.FluxTheme
import com.mskd.flux.ui.theme.SystemBarsAppearanceState
import com.mskd.flux.ui.theme.createColorScheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    val viewModel: AppViewModel by inject()
    val connectivityRepository: ConnectivityRepository by inject()
    private val externalPlayerAdapter: AndroidExternalPlayerAdapter by inject()
    private val playbackLaunch: PlaybackLaunch by inject()
    private val permissionsManager: AndroidPermissionsManager by inject()
    private val folderPicker: AndroidFolderPicker by inject()

    private var externalPlayerLauncher: ActivityResultLauncher<Intent>? = null
    private var permissionLauncher: ActivityResultLauncher<String>? = null
    private var folderPickerLauncher: ActivityResultLauncher<Uri?>? = null
    private var onUserLeaveHintCallback: (() -> Unit)? = null
    private var isFirstScreenReady = false
    private var preDrawListener: ViewTreeObserver.OnPreDrawListener? = null

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        // Registered once for the whole app: the result is recorded even when the user left the page.
        externalPlayerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (val outcome = externalPlayerAdapter.onResult(result.resultCode, result.data)) {
                is ExternalPlayerResult.Finished -> lifecycleScope.launch { playbackLaunch.onExternalResult(outcome.position) }
                is ExternalPlayerResult.Failed -> lifecycleScope.launch { playbackLaunch.onExternalFailure(outcome.cause) }
            }
        }.also { externalPlayerAdapter.attach(it) }

        permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            permissionsManager.onResult(isGranted)
        }.also { permissionsManager.attach(it) }

        folderPickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            folderPicker.onResult(uri)
        }.also { folderPicker.attach(it) }

        // Eagerly resolve viewModel before setContent so DataStore reads start immediately.
        viewModel.startingScreen

        setContent {

            val customization by viewModel.customization.collectAsState()
            val startingScreen by viewModel.startingScreen.collectAsState()
            val isOnline by connectivityRepository.isOnline.collectAsState(false)
            val systemBarsAppearance = remember { SystemBarsAppearanceState() }

            val isSystemDark = isSystemInDarkTheme()
            val isAppDark = when (customization.uiTheme) {
                UiCommon.THEME.DARK -> true
                UiCommon.THEME.LIGHT -> false
                else -> isSystemDark
            }
            val useLightIcons = isAppDark || systemBarsAppearance.forceLightIcons
            val enforceNavBarContrast = systemBarsAppearance.enforceNavigationBarContrast

            LaunchedEffect(useLightIcons, enforceNavBarContrast) {
                val barStyle = if (useLightIcons) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                // Must be set AFTER enableEdgeToEdge(), which resets it to false for light/dark SystemBarStyle.
                window.isNavigationBarContrastEnforced = enforceNavBarContrast
            }

            FluxTheme(
                isOnline = isOnline,
                customization = customization,
                systemBarsAppearance = systemBarsAppearance
            ) {

                startingScreen?.let { initialRoute ->
                    LaunchedEffect(Unit) {
                        viewModel.requestStartupPermissions()
                    }
                    SideEffect {
                        isFirstScreenReady = true
                    }
                    FluxNavigation(
                        effects = { nav ->
                            // The External player failed after it started: fall back to the Internal player.
                            LaunchedEffect(Unit) {
                                playbackLaunch.internalPlayerRequests.collect { media ->
                                    nav.navigate(Route.Player(params = PlayerParams.fromMedia(media)))
                                }
                            }
                        },
                        startingScreen = initialRoute,
                        customization = customization,
                        platformEntries = { nav ->
                            entry<Route.Catalog> {
                                CatalogScreen(
                                    navigate = { route -> nav.navigate(route) },
                                )
                            }
                            entry<Route.Movie> { entry ->
                                MovieScreen(
                                    navigate = { route -> nav.navigate(route) },
                                    onBack = { nav.onBack() },
                                    onIdentified = { artworkId, type -> nav.replace(identifiedDestination(artworkId = artworkId, type = type)) },
                                    artworkId = entry.artworkId,
                                    colorScheme = createColorScheme(
                                        theme = customization.uiTheme,
                                        color = customization.color ?: entry.rgb
                                    )
                                )
                            }
                            entry<Route.Season> { entry ->
                                SeasonScreen(
                                    navigate = { route -> nav.navigate(route) },
                                    onBack = { nav.onBack() },
                                    artworkId = entry.artworkId,
                                    season = entry.season,
                                    colorScheme = createColorScheme(
                                        theme = customization.uiTheme,
                                        color = customization.color ?: entry.rgb
                                    )
                                )
                            }
                            entry<Route.UnknownArtworks> {
                                UnknownScreen(
                                    navigate = { route -> nav.navigate(route) },
                                    onBack = { nav.onBack() },
                                )
                            }
                            entry<Route.Search> { entry ->
                                SearchScreen(
                                    navigate = { route -> nav.navigate(route) },
                                    onBack = { nav.onBack() },
                                    withType = entry.withType,
                                    withGenre = entry.withGenre
                                )
                            }
                            entry<Route.Player> { entry ->
                                PlayerScreen(
                                    params = entry.params,
                                    onBack = { nav.onBack() },
                                )
                            }
                        },
                    )
                }

            }

        }

        val contentView: View = findViewById(android.R.id.content)
        val listener = object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!isFirstScreenReady) return false
                contentView.viewTreeObserver.takeIf { it.isAlive }?.removeOnPreDrawListener(this)
                preDrawListener = null
                contentView.post {
                    window.setBackgroundDrawableResource(R.color.splash_background)
                }
                return true
            }
        }
        preDrawListener = listener
        contentView.viewTreeObserver.addOnPreDrawListener(listener)

    }

    override fun onResume() {
        super.onResume()
        viewModel.disableSystemFoldersIfNeeded()
    }

    override fun onDestroy() {
        preDrawListener?.let { listener ->
            findViewById<View>(android.R.id.content)?.viewTreeObserver
                ?.takeIf { it.isAlive }
                ?.removeOnPreDrawListener(listener)
            preDrawListener = null
        }
        externalPlayerLauncher?.let { externalPlayerAdapter.detach(it) }
        permissionLauncher?.let { permissionsManager.detach(it) }
        folderPickerLauncher?.let { folderPicker.detach(it) }
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()

        if (viewModel.settings.value.pipIsEnabled)
            onUserLeaveHintCallback?.invoke()

    }

    fun setOnUserLeaveHintCallback(callback: (() -> Unit)?) {
        onUserLeaveHintCallback = callback
    }

}