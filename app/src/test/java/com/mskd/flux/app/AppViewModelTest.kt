package com.mskd.flux.app

import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.datastore.domain.UserDataStore
import com.mskd.flux.features.customization.domain.datastore.CustomizationDataStore
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.navigation.domain.Route
import com.mskd.flux.report.CrashLogger
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import com.mskd.flux.ui.UiCommon
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first

class AppViewModelTest : FunSpec({

    fluxExtensions()

    lateinit var settingsFlow: MutableStateFlow<SettingsDataStore.State>
    lateinit var customizationFlow: MutableStateFlow<CustomizationDataStore.State>
    lateinit var playerFlow: MutableStateFlow<PlayerDataStore.State>
    lateinit var tokenFlow: MutableStateFlow<String>
    lateinit var userFlow: MutableStateFlow<UserDataStore.State>

    lateinit var settingsDataStore: SettingsDataStore
    lateinit var customizationDataStore: CustomizationDataStore
    lateinit var playerDataStore: PlayerDataStore
    lateinit var tokenDataStore: TokenDataStore
    lateinit var userDataStore: UserDataStore
    lateinit var crashLogger: CrashLogger
    lateinit var permissionsManager: PermissionsManager
    lateinit var viewModel: AppViewModel

    beforeTest {
        settingsFlow = MutableStateFlow(SettingsDataStore.State())
        customizationFlow = MutableStateFlow(CustomizationDataStore.State())
        playerFlow = MutableStateFlow(PlayerDataStore.State())
        tokenFlow = MutableStateFlow("")
        userFlow = MutableStateFlow(UserDataStore.State())

        settingsDataStore = mockk(relaxed = true) {
            every { flow } returns settingsFlow
        }
        customizationDataStore = mockk(relaxed = true) {
            every { flow } returns customizationFlow
        }
        playerDataStore = mockk(relaxed = true) {
            every { flow } returns playerFlow
        }
        tokenDataStore = mockk(relaxed = true) {
            every { flow } returns tokenFlow
        }
        userDataStore = mockk(relaxed = true) {
            every { flow } returns userFlow
        }
        crashLogger = mockk(relaxed = true)
        permissionsManager = mockk(relaxed = true)

        viewModel = AppViewModel(
            settingsDataStore = settingsDataStore,
            customizationDataStore = customizationDataStore,
            playerDataStore = playerDataStore,
            tokenDataStore = tokenDataStore,
            userDataStore = userDataStore,
            crashLogger = crashLogger,
            permissionsManager = permissionsManager,
        )
    }

    context("startingScreen") {

        test("emits Route.Setup when versionCode < 0") {
            userFlow.value = UserDataStore.State(versionCode = -1)

            val route = viewModel.startingScreen.first { it != null }

            route shouldBe Route.Setup
        }

        test("emits Route.Token(fromSetup = true) when versionCode >= 0 and tokenRequested is true") {
            val freshViewModel = AppViewModel(
                settingsDataStore = settingsDataStore,
                customizationDataStore = customizationDataStore,
                playerDataStore = playerDataStore,
                tokenDataStore = mockk(relaxed = true) {
                    every { flow } returns tokenFlow
                    every { tokenRequested } returns true
                },
                userDataStore = mockk(relaxed = true) {
                    every { flow } returns MutableStateFlow(UserDataStore.State(versionCode = 1))
                },
                crashLogger = crashLogger,
                permissionsManager = permissionsManager,
            )

            val route = freshViewModel.startingScreen.first { it != null }

            route shouldBe Route.Token(fromSetup = true)
        }

        test("emits Route.Catalog when versionCode >= 0 and tokenRequested is false") {
            val freshViewModel = AppViewModel(
                settingsDataStore = settingsDataStore,
                customizationDataStore = customizationDataStore,
                playerDataStore = playerDataStore,
                tokenDataStore = mockk(relaxed = true) {
                    every { flow } returns tokenFlow
                    every { tokenRequested } returns false
                },
                userDataStore = mockk(relaxed = true) {
                    every { flow } returns MutableStateFlow(UserDataStore.State(versionCode = 1))
                },
                crashLogger = crashLogger,
                permissionsManager = permissionsManager,
            )

            val route = freshViewModel.startingScreen.first { it != null }

            route shouldBe Route.Catalog
        }

        test("waits for initial customization before emitting startingScreen") {
            val sharedCustomizationFlow = MutableSharedFlow<CustomizationDataStore.State>()
            val freshViewModel = AppViewModel(
                settingsDataStore = settingsDataStore,
                customizationDataStore = mockk(relaxed = true) {
                    every { flow } returns sharedCustomizationFlow
                },
                playerDataStore = playerDataStore,
                tokenDataStore = mockk(relaxed = true) {
                    every { flow } returns tokenFlow
                    every { tokenRequested } returns false
                },
                userDataStore = mockk(relaxed = true) {
                    every { flow } returns MutableStateFlow(UserDataStore.State(versionCode = 1))
                },
                crashLogger = crashLogger,
                permissionsManager = permissionsManager,
            )

            freshViewModel.startingScreen.value shouldBe null

            sharedCustomizationFlow.emit(CustomizationDataStore.State(uiTheme = UiCommon.THEME.DARK))

            freshViewModel.customization.value.uiTheme shouldBe UiCommon.THEME.DARK
            freshViewModel.startingScreen.first { it != null } shouldBe Route.Catalog
        }

        test("still emits startingScreen if customization flow completes without emitting") {
            val freshViewModel = AppViewModel(
                settingsDataStore = settingsDataStore,
                customizationDataStore = mockk(relaxed = true) {
                    every { flow } returns emptyFlow()
                },
                playerDataStore = playerDataStore,
                tokenDataStore = mockk(relaxed = true) {
                    every { flow } returns tokenFlow
                    every { tokenRequested } returns false
                },
                userDataStore = mockk(relaxed = true) {
                    every { flow } returns MutableStateFlow(UserDataStore.State(versionCode = 1))
                },
                crashLogger = crashLogger,
                permissionsManager = permissionsManager,
            )

            val route = freshViewModel.startingScreen.first { it != null }

            route shouldBe Route.Catalog
        }
    }

    context("requestStartupPermissions") {

        test("requests NOTIFICATIONS when externalPlayer is true and permission is not granted") {
            playerFlow.value = PlayerDataStore.State(externalPlayer = true)
            every { permissionsManager.isGranted(Permission.NOTIFICATIONS) } returns false

            viewModel.requestStartupPermissions().join()

            coVerify(exactly = 1) { permissionsManager.request(Permission.NOTIFICATIONS) }
        }

        test("skips NOTIFICATIONS request when externalPlayer is false") {
            playerFlow.value = PlayerDataStore.State(externalPlayer = false)
            every { permissionsManager.isGranted(Permission.NOTIFICATIONS) } returns false

            viewModel.requestStartupPermissions().join()

            coVerify(exactly = 0) { permissionsManager.request(any()) }
        }

        test("skips NOTIFICATIONS request when permission is already granted") {
            playerFlow.value = PlayerDataStore.State(externalPlayer = true)
            every { permissionsManager.isGranted(Permission.NOTIFICATIONS) } returns true

            viewModel.requestStartupPermissions().join()

            coVerify(exactly = 0) { permissionsManager.request(any()) }
        }
    }

    context("disableSystemFoldersIfNeeded") {

        test("disables system folders when versionCode > 0 and STORAGE permission is not granted") {
            userFlow.value = UserDataStore.State(versionCode = 1)
            every { permissionsManager.isGranted(Permission.STORAGE) } returns false

            viewModel.disableSystemFoldersIfNeeded().join()

            coVerify(exactly = 1) { settingsDataStore.setSystemFolders(enabled = false) }
        }

        test("disables system folders when versionCode <= 0 and STORAGE permission is not granted") {
            userFlow.value = UserDataStore.State(versionCode = 0)
            every { permissionsManager.isGranted(Permission.STORAGE) } returns false

            viewModel.disableSystemFoldersIfNeeded().join()

            coVerify(exactly = 1) { settingsDataStore.setSystemFolders(enabled = false) }
        }

        test("does not disable system folders when STORAGE permission is granted") {
            userFlow.value = UserDataStore.State(versionCode = 1)
            every { permissionsManager.isGranted(Permission.STORAGE) } returns true

            viewModel.disableSystemFoldersIfNeeded().join()

            coVerify(exactly = 0) { settingsDataStore.setSystemFolders(enabled = false) }
        }
    }
})
