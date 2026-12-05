package com.mskd.flux.features.setup.presentation

import app.cash.turbine.test
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.features.setup.domain.model.SetupScreen
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

class SetupViewModelTest : FunSpec( {

    fluxExtensions()

    lateinit var settingsDataStore: SettingsDataStore
    lateinit var tokenDataStore: TokenDataStore
    lateinit var permissionsManager: PermissionsManager
    lateinit var viewModel: SetupViewModel

    beforeTest {

        settingsDataStore = mockk(relaxed = true)
        tokenDataStore = mockk(relaxed = true)
        permissionsManager = mockk(relaxed = true)

        viewModel = SetupViewModel(
            settingsDataStore = settingsDataStore,
            tokenDataStore = tokenDataStore,
            permissionsManager = permissionsManager
        )

    }

    context("onNextButton") {

        test("from WELCOME should navigate to SOURCES") {
            viewModel.uiState.test {

                // Given
                awaitItem()

                // When
                viewModel.handleIntent(SetupIntent.OnNextButton)

                // Then
                val screen = awaitItem().screen
                screen shouldBe SetupScreen.SOURCES

            }
        }

        test("from SOURCES, if systemFoldersEnabled is true and permission granted and token is requested, should enable system folders and emit NavigateToToken") {
            // Given : go to SOURCES screen
            coEvery { permissionsManager.request(Permission.STORAGE) } returns true
            every { tokenDataStore.tokenRequested } returns true
            viewModel.handleIntent(SetupIntent.OnNextButton)

            viewModel.event.test {

                // When
                viewModel.handleIntent(SetupIntent.OnNextButton)

                // Then
                coVerify(exactly = 1) { settingsDataStore.setSystemFolders(enabled = true) }
                awaitItem() shouldBe SetupEvent.NavigateToToken

            }
        }

        test("from SOURCES, if systemFoldersEnabled is true and permission granted and token is not requested, should enable system folders and emit NavigateToCatalog") {
            // Given : go to SOURCES screen
            coEvery { permissionsManager.request(Permission.STORAGE) } returns true
            every { tokenDataStore.tokenRequested } returns false
            viewModel.handleIntent(SetupIntent.OnNextButton)

            viewModel.event.test {

                // When
                viewModel.handleIntent(SetupIntent.OnNextButton)

                // Then
                coVerify(exactly = 1) { settingsDataStore.setSystemFolders(enabled = true) }
                awaitItem() shouldBe SetupEvent.NavigateToCatalog

            }
        }

        test("from SOURCES, if systemFoldersEnabled is true and permission denied, should not enable system folders and emit no event") {
            // Given : go to SOURCES screen
            coEvery { permissionsManager.request(Permission.STORAGE) } returns false
            viewModel.handleIntent(SetupIntent.OnNextButton)

            viewModel.event.test {

                // When
                viewModel.handleIntent(SetupIntent.OnNextButton)

                // Then
                coVerify(exactly = 0) { settingsDataStore.setSystemFolders(enabled = true) }
                expectNoEvents()

            }
        }

        test("from SOURCES, if system folders are disabled should emit NavigateToSources") {
            // Given : go to SOURCES screen, then change mode to CUSTOM
            viewModel.handleIntent(SetupIntent.OnNextButton)
            viewModel.handleIntent(SetupIntent.EnableSystemFolders(enabled = false))

            viewModel.event.test {

                // When
                viewModel.handleIntent(SetupIntent.OnNextButton)

                // Then
                awaitItem() shouldBe SetupEvent.NavigateToSources

            }
        }


    }

    test("EnableSystemFolders should change mode in SettingsDatastore") {
        viewModel.uiState.test {

            // Given
            awaitItem()

            // When
            viewModel.handleIntent(SetupIntent.EnableSystemFolders(enabled = false))

            // Then
            awaitItem().systemFoldersEnabled shouldBe false
            coVerify(exactly = 1) { settingsDataStore.setSystemFolders(enabled = false) }

        }
    }

})