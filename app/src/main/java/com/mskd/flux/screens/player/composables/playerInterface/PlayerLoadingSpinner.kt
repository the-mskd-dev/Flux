package com.mskd.flux.screens.player.composables.playerInterface

import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mskd.flux.ui.FluxPreview
import com.mskd.flux.ui.theme.FluxTheme

/**
 * The spinner shown while the video loads and the Interface is hidden. With the Interface visible, the play
 * button covers it and shows its own.
 */
@Composable
fun PlayerLoadingSpinner(
    modifier: Modifier = Modifier,
    isLoading: () -> Boolean
) {

    if (isLoading()) {
        CircularWavyProgressIndicator(modifier = modifier)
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
