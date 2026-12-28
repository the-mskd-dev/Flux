package com.mskd.flux.screens.player.composables.playerInterface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.theme.FluxTheme

// A ring around the centred play button (96dp, 16dp from its neighbours): wide enough to clear its corners
private val SpinnerSize = 120.dp
private val SpinnerStrokeWidth = 3.dp

/** Shown while the player opens, before there is a Media to play. */
@Composable
fun PlayerOpeningScreen(modifier: Modifier = Modifier) {

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }

}

/** The spinner shown while the video loads. It takes no input, so the playback buttons stay usable. */
@Composable
fun PlayerLoadingSpinner(
    modifier: Modifier = Modifier,
    isLoading: () -> Boolean
) {

    if (isLoading()) {
        CircularProgressIndicator(
            modifier = modifier.size(SpinnerSize),
            strokeWidth = SpinnerStrokeWidth,
        )
    }

}

@FluxPreview
@Composable
fun PlayerLoadingSpinner_Preview() {
    FluxTheme {
        Surface(color = Color.Black) {
            PlayerLoadingSpinner(isLoading = { true })
        }
    }
}
