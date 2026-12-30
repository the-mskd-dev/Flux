package com.mskd.flux.screens.player

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.ConstraintSet
import androidx.constraintlayout.compose.Dimension
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import com.mskd.flux.core.model.core.State
import com.mskd.flux.core.model.enums.Side
import com.mskd.flux.features.player.domain.model.PlayerParams
import com.mskd.flux.features.player.domain.model.ScreenFormat
import com.mskd.flux.features.player.domain.model.SubtitleCue
import com.mskd.flux.features.player.presentation.AmbientLevelStepper
import com.mskd.flux.features.player.presentation.AmbientOverlay
import com.mskd.flux.features.player.presentation.PlayerIntent
import com.mskd.flux.features.player.presentation.PlayerInterfaceState
import com.mskd.flux.features.player.presentation.PlayerOverlays
import com.mskd.flux.features.player.presentation.PlayerSession
import com.mskd.flux.features.player.presentation.PlayerViewModel
import com.mskd.flux.features.player.presentation.WindowStateHolder
import com.mskd.flux.features.player.presentation.calculatePlayerScale
import com.mskd.flux.features.player.presentation.displayAspectRatio
import com.mskd.flux.features.player.presentation.rememberWindowStateHolder
import com.mskd.flux.features.player.presentation.resolveAmbientDragSide
import com.mskd.flux.features.player.ui.PlayerBitmapSubtitles
import com.mskd.flux.features.player.ui.PlayerTextSubtitles
import com.mskd.flux.screens.player.composables.PlayerSideEffects
import com.mskd.flux.screens.player.composables.collectSelectedAsState
import com.mskd.flux.screens.player.composables.playerInterface.PlayerAmbientOverlay
import com.mskd.flux.screens.player.composables.playerInterface.PlayerBoostPill
import com.mskd.flux.screens.player.composables.playerInterface.PlayerInterface
import com.mskd.flux.screens.player.composables.playerInterface.PlayerLoadingSpinner
import com.mskd.flux.screens.player.composables.playerInterface.PlayerSeekOverlay
import com.mskd.flux.screens.player.composables.settings.PlayerSettings
import com.mskd.flux.ui.components.ErrorScreen
import com.mskd.flux.ui.components.LoadingScreen
import com.mskd.flux.ui.global.BackGesture
import com.mskd.flux.utils.extensions.description
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.oups_an_error_occured
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.time.Duration.Companion.seconds

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    params: PlayerParams,
    onBack: () -> Unit,
    viewModel: PlayerViewModel<Player> = koinViewModel(parameters = { parametersOf(params) })
) {

    val session by viewModel.session.collectAsStateWithLifecycle()
    val subtitles by viewModel.subtitles.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()

    val windowStateHolder = rememberWindowStateHolder()
    var interfaceVisibilityCountdown by remember { mutableIntStateOf(3) }

    PlayerSideEffects(
        viewModel = viewModel,
        windowStateHolder = windowStateHolder,
        onBack = onBack,
    )

    // Automatically hide interface after 5 seconds
    val showInterface by viewModel.interfaceState.collectSelectedAsState { it.showInterface }
    val hasSettingsSheet by viewModel.interfaceState.collectSelectedAsState { it.settingsSheet != null }
    val isInPip by viewModel.interfaceState.collectSelectedAsState { it.isInPip }
    val hasContent = session is State.Content
    val savedBrightness = (session as? State.Content)?.content?.savedBrightness
    val brightnessState = remember { BrightnessGestureState() }
    val currentIsInPip by rememberUpdatedState(isInPip)

    LaunchedEffect(savedBrightness) {
        if (brightnessState.active == null && !brightnessState.isDragging && savedBrightness != null) {
            brightnessState.active = savedBrightness
            if (!currentIsInPip) {
                windowStateHolder.setBrightnessPercent(savedBrightness)
            }
        }
    }

    LaunchedEffect(isInPip) {
        if (isInPip) {
            windowStateHolder.resetBrightness()
        } else {
            brightnessState.active?.let { windowStateHolder.setBrightnessPercent(it) }
        }
    }

    LaunchedEffect(hasContent, showInterface, hasSettingsSheet) {
        if (hasContent && showInterface && !hasSettingsSheet) {
            while (interfaceVisibilityCountdown > 0) {
                delay(1.seconds)
                interfaceVisibilityCountdown--
            }
            viewModel.handleIntent(PlayerIntent.ChangeInterfaceVisibility)
        }
    }

    BackGesture {
        interfaceVisibilityCountdown = 3
        viewModel.handleIntent(PlayerIntent.OnBackTap)
    }

    AnimatedContent(
        targetState = session,
        label = "CatalogScreenState",
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentKey = { state ->
            when (state) {
                is State.Loading -> "loading"
                is State.Error -> "error"
                is State.Content -> "content_${state.content.media.mediaId}"
            }
        }
    ) { state ->
        when (state) {
            is State.Loading -> LoadingScreen()
            is State.Error -> {

                ErrorScreen(
                    message = stringResource(Res.string.oups_an_error_occured),
                    description = state.description(),
                    onBackButtonClick = { viewModel.handleIntent(PlayerIntent.OnBackTap) }
                )

            }
            is State.Content -> {

                val focusRequester = remember { FocusRequester() }

                PlayerContent(
                    session = state.content,
                    interfaceState = viewModel.interfaceState,
                    overlays = viewModel.overlays,
                    isPlaying = viewModel.isPlaying,
                    volume = viewModel.volume,
                    windowStateHolder = windowStateHolder,
                    brightnessState = brightnessState,
                    subtitles = { subtitles },
                    progress = { progress },
                    focusRequester = focusRequester,
                    sendIntent = {
                        interfaceVisibilityCountdown = 3
                        viewModel.handleIntent(it)
                        focusRequester.requestFocus()
                    }
                )
            }
        }
    }

}

private class BrightnessGestureState(
    var active: Int? = null,
    var isDragging: Boolean = false,
)

@OptIn(UnstableApi::class, ExperimentalLayoutApi::class)
@Composable
private fun PlayerContent(
    session: PlayerSession<Player>,
    interfaceState: StateFlow<PlayerInterfaceState>,
    overlays: StateFlow<PlayerOverlays>,
    isPlaying: StateFlow<Boolean>,
    volume: Flow<Int>,
    windowStateHolder: WindowStateHolder,
    brightnessState: BrightnessGestureState,
    subtitles: () -> List<SubtitleCue>,
    progress: () -> Long,
    focusRequester: FocusRequester,
    sendIntent: (PlayerIntent) -> Unit
) {

    val infoWindow = LocalWindowInfo.current
    val isInPip by interfaceState.collectSelectedAsState { it.isInPip }

    var currentVideoSize by remember { mutableStateOf(session.player.videoSize) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    DisposableEffect(session.player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                currentVideoSize = videoSize
            }
        }
        session.player.addListener(listener)
        onDispose { session.player.removeListener(listener) }
    }

    val effectiveFormat = if (isInPip) ScreenFormat.FIT else session.screenFormat
    val targetScale = remember(currentVideoSize, infoWindow.containerSize, effectiveFormat, isInPip) {
        calculatePlayerScale(
            videoSize = currentVideoSize,
            containerSize = infoWindow.containerSize,
            screenFormat = effectiveFormat,
            isInPip = isInPip,
        )
    }
    val animatedScaleX = remember { Animatable(targetScale.scaleX) }
    val animatedScaleY = remember { Animatable(targetScale.scaleY) }
    var lastScreenFormat by remember { mutableStateOf(session.screenFormat) }
    var lastWasInPip by remember { mutableStateOf(isInPip) }

    LaunchedEffect(targetScale, session.screenFormat, isInPip) {
        val formatChangedByUser = session.screenFormat != lastScreenFormat && !isInPip && !lastWasInPip
        lastScreenFormat = session.screenFormat
        lastWasInPip = isInPip

        if (formatChangedByUser) {
            val spec = spring<Float>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessLow
            )
            launch { animatedScaleX.animateTo(targetScale.scaleX, spec) }
            launch { animatedScaleY.animateTo(targetScale.scaleY, spec) }
        } else {
            animatedScaleX.snapTo(targetScale.scaleX)
            animatedScaleY.snapTo(targetScale.scaleY)
        }
    }

    val currentSendIntent by rememberUpdatedState(sendIntent)
    val currentWindowStateHolder by rememberUpdatedState(windowStateHolder)
    val currentIsInPip by rememberUpdatedState(isInPip)
    val verticalExclusionInsets = WindowInsets.systemBarsIgnoringVisibility
        .union(WindowInsets.displayCutout)
        .union(WindowInsets.mandatorySystemGestures)
    val currentVerticalExclusionInsets by rememberUpdatedState(verticalExclusionInsets)
    val seekOverlay by overlays.collectSelectedAsState { it.seekOverlay }
    val isBoosting by overlays.collectSelectedAsState { it.isBoosting }
    val isLoading by overlays.collectSelectedAsState { it.isLoading }

    // The Ambient overlay is local to the screen: brightness is applied here, volume comes back from the VM
    var ambientOverlay by remember { mutableStateOf<AmbientOverlay?>(null) }
    var ambientTick by remember { mutableIntStateOf(0) }
    val showAmbient = remember {
        { type: AmbientOverlay.Type, value: Int ->
            ambientOverlay = AmbientOverlay(type = type, value = value)
            ambientTick++
        }
    }

    // Read through snapshotFlow so that ticks do not recompose the screen
    LaunchedEffect(Unit) {
        snapshotFlow { ambientTick }.collectLatest {
            if (it == 0) return@collectLatest
            delay(1.seconds)
            ambientOverlay = null
        }
    }

    val currentShowAmbient by rememberUpdatedState(showAmbient)

    LaunchedEffect(volume) {
        volume.collect { showAmbient(AmbientOverlay.Type.VOLUME, it) }
    }

    ConstraintLayout(
        modifier = Modifier
            .focusRequester(focusRequester)
            .focusable()
            .fillMaxSize()
            .background(Color.Black)
            .onKeyEvent { keyEvent ->

                if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false

                when (keyEvent.key) {
                    Key.Spacebar -> {
                        sendIntent(PlayerIntent.TogglePlayButton); true
                    }

                    Key.DirectionLeft, Key.MediaRewind -> {
                        sendIntent(PlayerIntent.OnFastRewind); true
                    }

                    Key.DirectionRight, Key.MediaFastForward -> {
                        sendIntent(PlayerIntent.OnFastForward); true
                    }

                    Key.MediaPrevious -> {
                        sendIntent(PlayerIntent.OnMediaPrevious); true
                    }

                    Key.MediaNext -> {
                        // A held key must not skip several Episodes
                        if (keyEvent.nativeKeyEvent.repeatCount == 0) sendIntent(PlayerIntent.OnMediaNext)
                        true
                    }

                    else -> false
                }

            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        // The release (or a cancelled gesture) always ends the boost
                        try {
                            tryAwaitRelease()
                        } finally {
                            currentSendIntent(PlayerIntent.EndBoostSpeed)
                        }
                    },
                    onLongPress = {
                        currentSendIntent(PlayerIntent.StartBoostSpeed)
                    },
                    onTap = { offset ->
                        val edgeMargin = 32.dp.toPx()
                        if (offset.x > edgeMargin && offset.x < (size.width - edgeMargin)) {
                            currentSendIntent(PlayerIntent.ChangeInterfaceVisibility)
                        }
                    },
                    onDoubleTap = { offset ->
                        val width = size.width
                        if (offset.x < (width * .4f)) {
                            currentSendIntent(PlayerIntent.OnFastRewind)
                        } else if (offset.x > (width * .6f)) {
                            currentSendIntent(PlayerIntent.OnFastForward)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                var side: Side? = null
                var pendingDelta = 0f
                var brightnessStepper: AmbientLevelStepper? = null
                var brightnessAdjusted = false

                fun flush() {
                    val delta = pendingDelta
                    if (delta == 0f || currentIsInPip) {
                        pendingDelta = 0f
                        return
                    }
                    pendingDelta = 0f
                    when (side) {
                        Side.LEFT -> {
                            val stepper = brightnessStepper ?: return
                            val target = stepper.step(delta)
                            val applied = currentWindowStateHolder.setBrightnessPercent(target) ?: target
                            brightnessState.active = applied
                            brightnessAdjusted = true
                            currentShowAmbient(AmbientOverlay.Type.BRIGHTNESS, applied)
                        }
                        Side.RIGHT -> currentSendIntent(PlayerIntent.OnVolumeChange(delta))
                        else -> {}
                    }
                }

                fun finishDrag() {
                    flush()
                    if (side == Side.LEFT && brightnessAdjusted) {
                        brightnessStepper?.currentPercent?.let { percent ->
                            currentSendIntent(PlayerIntent.SaveBrightness(percent))
                        }
                    }
                    brightnessState.isDragging = false
                    brightnessStepper = null
                    brightnessAdjusted = false
                    side = null
                }

                coroutineScope {
                    // Finger moves are accumulated and applied at most once per frame
                    val frameRequests = Channel<Unit>(Channel.CONFLATED)
                    launch {
                        for (request in frameRequests) {
                            withFrameNanos { }
                            flush()
                        }
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (currentIsInPip) return@awaitEachGesture

                        val resolvedSide = resolveAmbientDragSide(
                            touchX = down.position.x,
                            touchY = down.position.y,
                            viewportWidth = size.width.toFloat(),
                            viewportHeight = size.height.toFloat(),
                            minVerticalMarginPx = AmbientVerticalExclusionMinMargin.toPx(),
                            topInsetPx = currentVerticalExclusionInsets.getTop(this).toFloat(),
                            bottomInsetPx = currentVerticalExclusionInsets.getBottom(this).toFloat(),
                        ) ?: return@awaitEachGesture

                        var overSlop = 0f
                        val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                            change.consume()
                            overSlop = over
                        } ?: return@awaitEachGesture

                        if (currentIsInPip) return@awaitEachGesture

                        pendingDelta = 0f
                        brightnessAdjusted = false
                        side = resolvedSide
                        when (resolvedSide) {
                            Side.LEFT -> {
                                brightnessState.isDragging = true
                                brightnessStepper = AmbientLevelStepper(
                                    initialPercent = currentWindowStateHolder.currentBrightnessPercent(),
                                    minPercent = 1,
                                    maxPercent = 100,
                                )
                            }
                            Side.RIGHT -> currentSendIntent(PlayerIntent.StartVolumeDrag)
                        }

                        try {
                            if (overSlop != 0f && size.height > 0 && !currentIsInPip) {
                                pendingDelta += -overSlop / size.height
                                frameRequests.trySend(Unit)
                            }
                            verticalDrag(drag.id) { change ->
                                val dragAmount = change.positionChange().y
                                if (dragAmount != 0f && size.height > 0 && !currentIsInPip) {
                                    pendingDelta += -dragAmount / size.height
                                    frameRequests.trySend(Unit)
                                }
                                change.consume()
                            }
                        } finally {
                            finishDrag()
                        }
                    }
                }
            },
        constraintSet = playerConstraintSet(
            videoSize = currentVideoSize,
            textSubtitlesFillParent = effectiveFormat != ScreenFormat.FIT,
        )
    ) {

        ContentFrame(
            modifier = Modifier
                .layoutId("player")
                .graphicsLayer {
                    scaleX = animatedScaleX.value
                    scaleY = animatedScaleY.value
                },
            player = session.player
        )

        if (!isInPip) {

            // Bitmap cues follow the video's (scaleX, scaleY) around the fitted box so authored signs stay aligned
            PlayerBitmapSubtitles(
                modifier = Modifier.layoutId("bitmapSubtitles"),
                cues = subtitles,
                scaleX = { animatedScaleX.value },
                scaleY = { animatedScaleY.value },
            )

            // Text cues stay unscaled inside the visible video area (fitted box in Fit, full screen in Crop/Stretch)
            PlayerTextSubtitles(
                modifier = Modifier.layoutId("textSubtitles"),
                cues = subtitles,
                subtitleStyle = session.subtitleStyle,
            )

            // Under the Interface: a node drawn over the play button would hide it from accessibility services
            PlayerLoadingSpinner(
                modifier = Modifier.layoutId("loadingSpinner"),
                isLoading = { isLoading }
            )

            PlayerInterface(
                modifier = Modifier.layoutId("playerInterface"),
                session = session,
                interfaceState = interfaceState,
                overlays = overlays,
                isPlaying = isPlaying,
                progress = progress,
                sendIntent = sendIntent,
            )

            PlayerSeekOverlay(
                layoutIdLeft = "leftSeekOverlay",
                layoutIdRight = "rightSeekOverlay",
                seekOverlay = { seekOverlay }
            )

            PlayerAmbientOverlay(
                modifier = Modifier.layoutId("ambientOverlay"),
                ambientOverlay = { ambientOverlay }
            )

            PlayerBoostPill(
                modifier = Modifier.layoutId("boostPill"),
                isBoosting = { isBoosting }
            )

        }

    }

    PlayerSettings(
        session = session,
        interfaceState = interfaceState,
        overlays = overlays,
        sendIntent = sendIntent
    )

}

private val AmbientVerticalExclusionMinMargin = 48.dp

@OptIn(UnstableApi::class)
@Composable
fun playerConstraintSet(
    videoSize: VideoSize,
    textSubtitlesFillParent: Boolean,
) = remember(videoSize, textSubtitlesFillParent) {
    ConstraintSet {

        // Same ratio ContentFrame fits the picture to (non-square pixels included), so the box is the picture
        val playerRatio = videoSize.displayAspectRatio?.let { "$it:1" } ?: "16:9"

        val (player, bitmapSubtitles, textSubtitles, playerInterface, leftSeekOverlay, rightSeekOverlay, ambientOverlay, boostPill) = createRefsFor(
            "player",
            "bitmapSubtitles",
            "textSubtitles",
            "playerInterface",
            "leftSeekOverlay",
            "rightSeekOverlay",
            "ambientOverlay",
            "boostPill"
        )

        val loadingSpinner = createRefFor("loadingSpinner")

        val leftGuideline = createGuidelineFromStart(.33f)
        val rightGuideline = createGuidelineFromEnd(.33f)

        constrain(player) {
            top.linkTo(parent.top)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            bottom.linkTo(parent.bottom)
            width = Dimension.fillToConstraints
            height = Dimension.ratio(playerRatio)
        }

        // Same box as the player (the fitted picture): bitmap cues scale with the video frame
        constrain(bitmapSubtitles) {
            top.linkTo(player.top)
            start.linkTo(player.start)
            end.linkTo(player.end)
            bottom.linkTo(player.bottom)
            width = Dimension.fillToConstraints
            height = Dimension.fillToConstraints
        }

        // Visible video bounds: fitted box in Fit mode, full viewport in Crop and Stretch modes
        constrain(textSubtitles) {
            val textTarget = if (textSubtitlesFillParent) parent else player
            top.linkTo(textTarget.top)
            start.linkTo(textTarget.start)
            end.linkTo(textTarget.end)
            bottom.linkTo(textTarget.bottom)
            width = Dimension.fillToConstraints
            height = Dimension.fillToConstraints
        }

        constrain(playerInterface) {
            top.linkTo(parent.top)
            start.linkTo(parent.start)
            end.linkTo(parent.end)
            bottom.linkTo(parent.bottom)
            width = Dimension.fillToConstraints
            height = Dimension.fillToConstraints
        }

        constrain(leftSeekOverlay) {
            top.linkTo(parent.top)
            start.linkTo(parent.start)
            end.linkTo(leftGuideline)
            bottom.linkTo(parent.bottom)
            width = Dimension.fillToConstraints
            height = Dimension.fillToConstraints
        }

        constrain(rightSeekOverlay) {
            top.linkTo(parent.top)
            start.linkTo(rightGuideline)
            end.linkTo(parent.end)
            bottom.linkTo(parent.bottom)
            width = Dimension.fillToConstraints
            height = Dimension.fillToConstraints
        }

        constrain(ambientOverlay) {
            centerTo(parent)
        }

        constrain(loadingSpinner) {
            centerTo(parent)
        }

        constrain(boostPill) {
            top.linkTo(parent.top)
            centerHorizontallyTo(parent)
        }

    }
}