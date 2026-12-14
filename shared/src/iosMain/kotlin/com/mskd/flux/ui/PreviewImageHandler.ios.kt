package com.mskd.flux.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler

@OptIn(ExperimentalCoilApi::class)
@Composable
actual fun rememberPreviewImageHandler(): AsyncImagePreviewHandler = remember {
    AsyncImagePreviewHandler { ColorImage(Color.DarkGray.toArgb()) }
}
