package com.mskd.flux.features.sources.presentation

import app.cash.turbine.test
import com.mskd.flux.core.model.core.State
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.features.catalog.domain.model.SyncType
import com.mskd.flux.features.catalog.domain.usecase.syncCatalog.SyncCatalogUseCase
import com.mskd.flux.features.settings.domain.datastore.SettingsDataStore
import com.mskd.flux.features.sources.domain.model.UserFolder
import com.mskd.flux.features.sources.domain.usecase.AddSourceUseCase
import com.mskd.flux.features.sources.domain.usecase.DeleteSourceUseCase
import com.mskd.flux.features.sources.domain.usecase.FlowSourcesUseCase
import com.mskd.flux.features.token.domain.datastore.TokenDataStore
import com.mskd.flux.system.FolderPicker
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Exhaustive
import io.kotest.property.checkAll
import io.kotest.property.exhaustive.boolean
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SourcesViewModelTest : FunSpec({

    val testDispatcher = StandardTestDispatcher()

    beforeTest { Dispatchers.setMain(testDispatcher) }
    afterTest { Dispatchers.resetMain() }

    fun createViewModel(
        fromSetup: Boolean = false,
        folders: List<UserFolder> = emptyList(),
        settingsDataStore: SettingsDataStore = mockk(relaxed = true) {
            every { flow } returns MutableStateFlow(SettingsDataStore.State())
        },
        tokenDataStore: TokenDataStore = mockk(relaxed = true),
        addSourceUseCase: AddSourceUseCase = mockk(relaxed = true),
        deleteSourceUseCase: DeleteSourceUseCase = mockk(relaxed = true),
        syncCatalogUseCase: SyncCatalogUseCase = mockk(relaxed = true),
        permissionsManager: PermissionsManager = mockk(relaxed = true),
        folderPicker: FolderPicker = mockk(relaxed = true),
    ): SourcesViewModel {

        val flowSourcesUseCase = mockk<FlowSourcesUseCase>()
        every { flowSourcesUseCase() } returns flowOf(folders)

        return SourcesViewModel(
            fromSetup = fromSetup,
            settingsDataStore = settingsDataStore,
            tokenDataStore = tokenDataStore,
            flowSourcesUseCase = flowSourcesUseCase,
            addSourceUseCase = addSourceUseCase,
            deleteSourceUseCase = deleteSourceUseCase,
            syncCatalogUseCase = syncCatalogUseCase,
            permissionsManager = permissionsManager,
            folderPicker = folderPicker,
        )
    }

    //region uiState

    test("uiState returns folders from flowSourcesUseCase") {
        val folders = listOf(
            UserFolder(path = "path/1", isAvailable = true),
            UserFolder(path = "path/2", isAvailable = true)
        )
        val viewModel = createViewModel(folders = folders)

        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val state = expectMostRecentItem()
            (state.state as State.Content).content.folders shouldBe folders
        }
    }

    test("uiState returns fromSetup in content") {
        checkAll(Exhaustive.boolean()) { fromSetup ->
            val viewModel = createViewModel(fromSetup = fromSetup)

            viewModel.uiState.test {
                testDispatcher.scheduler.advanceUntilIdle()
                val state = expectMostRecentItem()
                (state.state as State.Content).content.fromSetup shouldBe fromSetup
            }
        }
    }

    //endregion

    //region Navigation

    test("OnBackTap - after adding folder via OpenFolderSelection, calls syncCatalogUseCase with Light sync") {
        val folderPicker = mockk<FolderPicker> {
            coEvery { pickFolder() } returns "content://some/path"
        }
        val syncCatalogUseCase = mockk<SyncCatalogUseCase>(relaxed = true)
        val viewModel = createViewModel(
            syncCatalogUseCase = syncCatalogUseCase,
            folderPicker = folderPicker,
        )

        viewModel.handleIntent(SourcesIntent.OpenFolderSelection)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnBackTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.BackToPreviousScreen
        }

        coVerify { syncCatalogUseCase(type = SyncType.LIGHT) }
    }

    test("OnBackTap - without changes, doesn't call syncCatalogUseCase") {
        val syncCatalogUseCase = mockk<SyncCatalogUseCase>(relaxed = true)
        val viewModel = createViewModel(syncCatalogUseCase = syncCatalogUseCase)

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnBackTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.BackToPreviousScreen
        }

        coVerify(exactly = 0) { syncCatalogUseCase(type = any()) }
    }

    test("OnBackTap - when fromSetup is true and folder added, emits BackToPreviousScreen without calling syncCatalogUseCase") {
        val folderPicker = mockk<FolderPicker> {
            coEvery { pickFolder() } returns "content://some/path"
        }
        val syncCatalogUseCase = mockk<SyncCatalogUseCase>(relaxed = true)
        val viewModel = createViewModel(
            fromSetup = true,
            syncCatalogUseCase = syncCatalogUseCase,
            folderPicker = folderPicker,
        )

        viewModel.handleIntent(SourcesIntent.OpenFolderSelection)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnBackTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.BackToPreviousScreen
        }

        coVerify(exactly = 0) { syncCatalogUseCase(type = any()) }
    }

    test("OnNextTap - navigate to Token if needed") {
        val tokenDataStore = mockk<TokenDataStore>(relaxed = true) {
            coEvery { tokenRequested } returns true
        }
        val viewModel = createViewModel(tokenDataStore = tokenDataStore)

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnNextTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.NavigateToToken
        }
    }

    test("OnNextTap - navigate to Catalog if no token is needed") {
        val tokenDataStore = mockk<TokenDataStore>(relaxed = true) {
            coEvery { tokenRequested } returns false
        }
        val viewModel = createViewModel(tokenDataStore = tokenDataStore)

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnNextTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.NavigateToCatalog
        }
    }

    // endregion

    //region System

    test("OnSystemFoldersSwitch - when disabled and permission granted, enables system folders and OnBackTap triggers Light sync") {
        // Given
        val settingsDataStore = mockk<SettingsDataStore>(relaxed = true) {
            coEvery { flow } returns MutableStateFlow(SettingsDataStore.State(systemFoldersEnabled = false))
        }
        val permissionsManager = mockk<PermissionsManager> {
            coEvery { request(Permission.STORAGE) } returns true
        }
        val syncCatalogUseCase = mockk<SyncCatalogUseCase>(relaxed = true)
        val viewModel = createViewModel(
            settingsDataStore = settingsDataStore,
            syncCatalogUseCase = syncCatalogUseCase,
            permissionsManager = permissionsManager,
        )

        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()

            // When
            viewModel.handleIntent(SourcesIntent.OnSystemFoldersSwitch)
            testDispatcher.scheduler.advanceUntilIdle()

            // Then
            coVerify(exactly = 1) { permissionsManager.request(Permission.STORAGE) }
            coVerify(exactly = 1) { settingsDataStore.setSystemFolders(enabled = true) }
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnBackTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.BackToPreviousScreen
        }

        coVerify(exactly = 1) { syncCatalogUseCase(type = SyncType.LIGHT) }
    }

    test("OnSystemFoldersSwitch - when disabled and permission denied, does not enable system folders and OnBackTap does not sync") {
        // Given
        val settingsDataStore = mockk<SettingsDataStore>(relaxed = true) {
            coEvery { flow } returns MutableStateFlow(SettingsDataStore.State(systemFoldersEnabled = false))
        }
        val permissionsManager = mockk<PermissionsManager> {
            coEvery { request(Permission.STORAGE) } returns false
        }
        val syncCatalogUseCase = mockk<SyncCatalogUseCase>(relaxed = true)
        val viewModel = createViewModel(
            settingsDataStore = settingsDataStore,
            syncCatalogUseCase = syncCatalogUseCase,
            permissionsManager = permissionsManager,
        )

        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()

            // When
            viewModel.handleIntent(SourcesIntent.OnSystemFoldersSwitch)
            testDispatcher.scheduler.advanceUntilIdle()

            // Then
            coVerify(exactly = 1) { permissionsManager.request(Permission.STORAGE) }
            coVerify(exactly = 0) { settingsDataStore.setSystemFolders(enabled = true) }
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnBackTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.BackToPreviousScreen
        }

        coVerify(exactly = 0) { syncCatalogUseCase(type = any()) }
    }

    test("OnSystemFoldersSwitch - if value is set to false, disable system folders") {
        val settingsDataStore = mockk<SettingsDataStore>(relaxed = true) {
            coEvery { flow } returns MutableStateFlow(SettingsDataStore.State(systemFoldersEnabled = true))
        }
        val viewModel = createViewModel(settingsDataStore = settingsDataStore)

        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()

            // When
            viewModel.handleIntent(SourcesIntent.OnSystemFoldersSwitch)
            testDispatcher.scheduler.advanceUntilIdle()

            // Then
            coVerify { settingsDataStore.setSystemFolders(enabled = false) }
            cancelAndIgnoreRemainingEvents()
        }
    }

    //endregion

    //region Add

    test("OpenFolderSelection - when folderPicker returns path, adds SAF folder and OnBackTap triggers Light sync") {
        val folderPicker = mockk<FolderPicker> {
            coEvery { pickFolder() } returns "content://some/path"
        }
        val addSourceUseCase = mockk<AddSourceUseCase>(relaxed = true)
        val syncCatalogUseCase = mockk<SyncCatalogUseCase>(relaxed = true)
        val viewModel = createViewModel(
            addSourceUseCase = addSourceUseCase,
            syncCatalogUseCase = syncCatalogUseCase,
            folderPicker = folderPicker,
        )

        viewModel.handleIntent(SourcesIntent.OpenFolderSelection)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { folderPicker.pickFolder() }
        coVerify(exactly = 1) {
            addSourceUseCase(
                folder = UserFolder(path = "content://some/path", isAvailable = true, source = FileSource.SAF)
            )
        }

        viewModel.event.test {
            viewModel.handleIntent(SourcesIntent.OnBackTap)
            testDispatcher.scheduler.advanceUntilIdle()
            awaitItem() shouldBe SourcesEvent.BackToPreviousScreen
        }

        coVerify(exactly = 1) { syncCatalogUseCase(type = SyncType.LIGHT) }
    }

    test("OpenFolderSelection - when folderPicker returns null, does not call addSourceUseCase") {
        val folderPicker = mockk<FolderPicker> {
            coEvery { pickFolder() } returns null
        }
        val addSourceUseCase = mockk<AddSourceUseCase>(relaxed = true)
        val syncCatalogUseCase = mockk<SyncCatalogUseCase>(relaxed = true)
        val viewModel = createViewModel(
            addSourceUseCase = addSourceUseCase,
            syncCatalogUseCase = syncCatalogUseCase,
            folderPicker = folderPicker,
        )

        viewModel.handleIntent(SourcesIntent.OpenFolderSelection)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { folderPicker.pickFolder() }
        coVerify(exactly = 0) { addSourceUseCase(folder = any()) }
    }

    //endregion

    //region Delete

    test("Delete - put the folder in waitingDeleteFolder") {
        // Given
        val folder = UserFolder(path = "path/x", isAvailable = true)
        val viewModel = createViewModel()

        // When
        viewModel.handleIntent(SourcesIntent.Delete(folder = folder))
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val content = (expectMostRecentItem().state as? State.Content)?.content
            content?.waitingDeleteFolder shouldBe folder
        }
    }

    test("Delete - finalize previous deletion, then put the folder in waitingDeleteFolder") {
        // Given
        val folder = UserFolder(path = "path/x", isAvailable = true)
        val folder2 = UserFolder(path = "path/y", isAvailable = true)
        val deleteSourceUseCase = mockk<DeleteSourceUseCase>(relaxed = true)
        val viewModel = createViewModel(deleteSourceUseCase = deleteSourceUseCase)

        viewModel.handleIntent(SourcesIntent.Delete(folder = folder))
        testDispatcher.scheduler.advanceUntilIdle()

        // When
        viewModel.handleIntent(SourcesIntent.Delete(folder = folder2))
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        coVerify { deleteSourceUseCase(folder = folder, deleteMedias = true) }

        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val content = (expectMostRecentItem().state as? State.Content)?.content
            content?.waitingDeleteFolder shouldBe folder2
        }
    }

    test("UndoDelete - remove folder from waitingDeleteFolder") {
        // Given
        val folder = UserFolder(path = "path/x", isAvailable = true)
        val viewModel = createViewModel()
        viewModel.handleIntent(SourcesIntent.Delete(folder = folder))
        testDispatcher.scheduler.advanceUntilIdle()

        // When
        viewModel.handleIntent(SourcesIntent.UndoDelete)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val content = (expectMostRecentItem().state as? State.Content)?.content
            content?.waitingDeleteFolder shouldBe null
        }
    }

    test("FinalizeDelete - calls deleteSourceUseCase") {
        // Given
        val folder = UserFolder(path = "path/x", isAvailable = true)
        val deleteSourceUseCase = mockk<DeleteSourceUseCase>(relaxed = true)
        val viewModel = createViewModel(deleteSourceUseCase = deleteSourceUseCase)
        viewModel.handleIntent(SourcesIntent.Delete(folder = folder))
        testDispatcher.scheduler.advanceUntilIdle()

        // When
        viewModel.handleIntent(SourcesIntent.FinalizeDelete)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        coVerify { deleteSourceUseCase(folder = folder, deleteMedias = true) }

        viewModel.uiState.test {
            testDispatcher.scheduler.advanceUntilIdle()
            val content = (expectMostRecentItem().state as? State.Content)?.content
            content?.waitingDeleteFolder shouldBe null
        }
    }

    //endregion

})