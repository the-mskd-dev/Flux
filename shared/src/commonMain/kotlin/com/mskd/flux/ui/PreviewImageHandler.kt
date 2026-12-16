package com.mskd.flux.ui

import androidx.compose.runtime.Composable
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler

@OptIn(ExperimentalCoilApi::class)
@Composable
expect fun rememberPreviewImageHandler(): AsyncImagePreviewHandler
