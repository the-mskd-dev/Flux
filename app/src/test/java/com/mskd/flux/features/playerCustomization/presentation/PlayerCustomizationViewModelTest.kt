package com.mskd.flux.features.playerCustomization.presentation

import app.cash.turbine.test
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.features.player.domain.datastore.PlayerDataStore
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.withFirst
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import com.mskd.flux.ui.text.TextProvider
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.auto_play_countdown
import flux.shared.generated.resources.auto_play_countdown_none
import flux.shared.generated.resources.button_forward
import flux.shared.generated.resources.button_rewind
import flux.shared.generated.resources.decoder_mode
import flux.shared.generated.resources.decoder_mode_fallback_note
import flux.shared.generated.resources.decoder_mode_hw_desc
import flux.shared.generated.resources.decoder_mode_hw_plus_desc
import flux.shared.generated.resources.decoder_mode_sw_desc
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow

class PlayerCustomizationViewModelTest : FunSpec({

    fluxExtensions()

    lateinit var playerFlow: MutableStateFlow<PlayerDataStore.State>
    lateinit var playerDataStore: PlayerDataStore
    lateinit var permissionsManager: PermissionsManager
    lateinit var viewModel: PlayerCustomizationViewModel

    beforeTest {
        playerFlow = MutableStateFlow(PlayerDataStore.State())
        playerDataStore = mockk(relaxed = true) {
            every { flow } returns playerFlow
        }
        permissionsManager = mockk(relaxed = true)
        viewModel = PlayerCustomizationViewModel(
            playerDataStore = playerDataStore,
            permissionsManager = permissionsManager,
        )
    }

    test("uiState maps PlayerDataStore.State fields") {
        playerFlow.value = PlayerDataStore.State(
            rewindValue = 30,
            forwardValue = 5,
            waveProgress = false,
            externalPlayer = true,
            pipIsEnabled = false,
            autoPlayNextEpisode = false,
            autoPlayCountdown = 15,
            decoderOrder = DecoderMode.entries.withFirst(DecoderMode.SW),
        )

        viewModel.uiState.test {
            val state = awaitItem()
            state.rewindValue shouldBe 30
            state.forwardValue shouldBe 5
            state.waveProgress shouldBe false
            state.useExternalPlayer shouldBe true
            state.pipIsEnabled shouldBe false
            state.autoPlayNextEpisode shouldBe false
            state.autoPlayCountdown shouldBe 15
            state.decoderOrder shouldBe listOf(DecoderMode.SW, DecoderMode.HW, DecoderMode.HW_PLUS)
            state.optionsDialog shouldBe null
            cancelAndConsumeRemainingEvents()
        }
    }

    test("ShowRewindDialog and HideDialog update optionsDialog") {
        viewModel.uiState.test {
            awaitItem().optionsDialog shouldBe null

            viewModel.handleIntent(PlayerCustomizationIntent.ShowRewindDialog)
            val dialog = awaitItem().optionsDialog!!
            dialog.titleResId shouldBe Res.string.button_rewind
            dialog.currentValue shouldBe 10
            dialog.options.map { it.value } shouldBe listOf(5, 10, 30)

            viewModel.handleIntent(PlayerCustomizationIntent.HideDialog)
            awaitItem().optionsDialog shouldBe null
            cancelAndConsumeRemainingEvents()
        }
    }

    test("ShowForwardDialog opens forward options dialog") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(PlayerCustomizationIntent.ShowForwardDialog)
            val dialog = awaitItem().optionsDialog!!
            dialog.titleResId shouldBe Res.string.button_forward
            dialog.currentValue shouldBe 10
            dialog.options.map { it.value } shouldBe listOf(5, 10, 30)
            cancelAndConsumeRemainingEvents()
        }
    }

    test("ShowAutoPlayCountdownDialog opens countdown options dialog with none for 0") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(PlayerCustomizationIntent.ShowAutoPlayCountdownDialog)
            val dialog = awaitItem().optionsDialog!!
            dialog.titleResId shouldBe Res.string.auto_play_countdown
            dialog.currentValue shouldBe 10
            dialog.options.map { it.value } shouldBe listOf(0, 5, 10, 15)
            dialog.options.first().label shouldBe TextProvider.Resource(Res.string.auto_play_countdown_none)
            dialog.options[1].label shouldBe TextProvider.Static("5sec")
            cancelAndConsumeRemainingEvents()
        }
    }

    test("ShowDecoderModeDialog opens the dialog on the first mode of the order with a description per option") {
        playerFlow.value = PlayerDataStore.State(decoderOrder = DecoderMode.entries.withFirst(DecoderMode.HW_PLUS))

        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(PlayerCustomizationIntent.ShowDecoderModeDialog)
            val dialog = awaitItem().optionsDialog!!
            dialog.titleResId shouldBe Res.string.decoder_mode
            dialog.currentValue shouldBe DecoderMode.HW_PLUS
            dialog.options.map { it.value } shouldBe listOf(DecoderMode.HW, DecoderMode.HW_PLUS, DecoderMode.SW)
            dialog.options.map { it.label } shouldBe listOf("HW", "HW+", "SW").map { TextProvider.Static(it) }
            dialog.options.map { it.description } shouldBe listOf(
                TextProvider.Resource(Res.string.decoder_mode_hw_desc),
                TextProvider.Resource(Res.string.decoder_mode_hw_plus_desc),
                TextProvider.Resource(Res.string.decoder_mode_sw_desc),
            )
            dialog.note shouldBe TextProvider.Resource(Res.string.decoder_mode_fallback_note)
            cancelAndConsumeRemainingEvents()
        }
    }

    test("SetDecoderMode moves the mode to the top of the saved order, even before the state is collected") {
        playerFlow.value = PlayerDataStore.State(
            decoderOrder = listOf(DecoderMode.HW_PLUS, DecoderMode.SW, DecoderMode.HW),
        )

        viewModel.handleIntent(PlayerCustomizationIntent.SetDecoderMode(DecoderMode.HW))

        coVerify(timeout = 2000, exactly = 1) {
            playerDataStore.setDecoderOrder(listOf(DecoderMode.HW, DecoderMode.HW_PLUS, DecoderMode.SW))
        }
    }

    test("SetDecoderMode saves the order and closes dialog") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(PlayerCustomizationIntent.ShowDecoderModeDialog)
            awaitItem().optionsDialog?.titleResId shouldBe Res.string.decoder_mode

            viewModel.handleIntent(PlayerCustomizationIntent.SetDecoderMode(DecoderMode.SW))
            awaitItem().optionsDialog shouldBe null
            coVerify(exactly = 1) { playerDataStore.setDecoderOrder(DecoderMode.entries.withFirst(DecoderMode.SW)) }
            cancelAndConsumeRemainingEvents()
        }
    }

    test("SetRewindValue updates datastore and closes dialog") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(PlayerCustomizationIntent.ShowRewindDialog)
            awaitItem().optionsDialog?.titleResId shouldBe Res.string.button_rewind

            viewModel.handleIntent(PlayerCustomizationIntent.SetRewindValue(30))
            awaitItem().optionsDialog shouldBe null
            coVerify(exactly = 1) { playerDataStore.setRewindValue(30) }
            cancelAndConsumeRemainingEvents()
        }
    }

    test("SetForwardValue updates datastore and closes dialog") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(PlayerCustomizationIntent.ShowForwardDialog)
            awaitItem().optionsDialog?.titleResId shouldBe Res.string.button_forward

            viewModel.handleIntent(PlayerCustomizationIntent.SetForwardValue(5))
            awaitItem().optionsDialog shouldBe null
            coVerify(exactly = 1) { playerDataStore.setForwardValue(5) }
            cancelAndConsumeRemainingEvents()
        }
    }

    test("SetAutoPlayCountdown updates datastore and closes dialog") {
        viewModel.uiState.test {
            awaitItem()

            viewModel.handleIntent(PlayerCustomizationIntent.ShowAutoPlayCountdownDialog)
            awaitItem().optionsDialog?.titleResId shouldBe Res.string.auto_play_countdown

            viewModel.handleIntent(PlayerCustomizationIntent.SetAutoPlayCountdown(0))
            awaitItem().optionsDialog shouldBe null
            coVerify(exactly = 1) { playerDataStore.setAutoPlayCountdown(0) }
            cancelAndConsumeRemainingEvents()
        }
    }

    test("switch intents update PlayerDataStore") {
        viewModel.handleIntent(PlayerCustomizationIntent.OnWaveProgressCheck(false)).join()
        viewModel.handleIntent(PlayerCustomizationIntent.OnEnablePipCheck(false)).join()
        viewModel.handleIntent(PlayerCustomizationIntent.OnAutoPlayNextEpisodeCheck(false)).join()

        coVerify(exactly = 1) { playerDataStore.setWaveProgress(false) }
        coVerify(exactly = 1) { playerDataStore.setEnablePip(false) }
        coVerify(exactly = 1) { playerDataStore.setAutoPlayNextEpisode(false) }
    }

    test("OnExternalPlayerCheck true requests NOTIFICATIONS when not granted") {
        every { permissionsManager.isGranted(Permission.NOTIFICATIONS) } returns false

        viewModel.handleIntent(PlayerCustomizationIntent.OnExternalPlayerCheck(true)).join()

        coVerify(exactly = 1) { playerDataStore.setExternalPlayer(true) }
        coVerify(exactly = 1) { permissionsManager.request(Permission.NOTIFICATIONS) }
    }

    test("OnExternalPlayerCheck true skips NOTIFICATIONS request when already granted") {
        every { permissionsManager.isGranted(Permission.NOTIFICATIONS) } returns true

        viewModel.handleIntent(PlayerCustomizationIntent.OnExternalPlayerCheck(true)).join()

        coVerify(exactly = 1) { playerDataStore.setExternalPlayer(true) }
        coVerify(exactly = 0) { permissionsManager.request(any()) }
    }

    test("OnExternalPlayerCheck false does not request NOTIFICATIONS") {
        every { permissionsManager.isGranted(Permission.NOTIFICATIONS) } returns false

        viewModel.handleIntent(PlayerCustomizationIntent.OnExternalPlayerCheck(false)).join()

        coVerify(exactly = 1) { playerDataStore.setExternalPlayer(false) }
        coVerify(exactly = 0) { permissionsManager.request(any()) }
    }

    test("OnBackTap emits BackToPreviousScreen") {
        viewModel.event.test {
            viewModel.handleIntent(PlayerCustomizationIntent.OnBackTap)
            awaitItem() shouldBe PlayerCustomizationEvent.BackToPreviousScreen
        }
    }

})
