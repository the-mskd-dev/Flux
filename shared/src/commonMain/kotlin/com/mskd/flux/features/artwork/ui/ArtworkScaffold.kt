package com.mskd.flux.features.artwork.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.features.artwork.ui.composables.ArtworkHeader
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.plus

@Composable
fun ArtworkScaffold(
    fullArtwork: FullArtwork,
    selectedMedia: Media? = null,
    pageType: ArtworkPageType,
    onBack: () -> Unit,
    onImageClick: () -> Unit = {},
    hideSpoil: Boolean = false,
    topBarActions: @Composable (RowScope.() -> Unit),
    buttons: @Composable ((Modifier) -> Unit)? = null,
    dialogs: @Composable () -> Unit = {},
    content: LazyListScope.(startPadding: Dp, endPadding: Dp) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current

    FluxScaffold(
        title = fullArtwork.artwork.title,
        animatedTitle = true,
        onBackTap = onBack,
        actions = topBarActions
    ) { innerPadding ->

        val startPadding = innerPadding.calculateStartPadding(layoutDirection)
        val endPadding = innerPadding.calculateEndPadding(layoutDirection)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(Design.Space.large),
            contentPadding = innerPadding.plus(
                includeTop = false,
                horizontal = Design.Space.medium,
            ),
        ) {
            item {

                ArtworkHeader(
                    modifier = Modifier
                        .bleedHorizontal(
                            start = startPadding,
                            end = endPadding,
                        ),
                    fullArtwork = fullArtwork,
                    selectedMedia = selectedMedia,
                    pageType = pageType,
                    hideSpoil = hideSpoil,
                    onImageClick = onImageClick,
                    buttons = buttons
                )

            }

            content(startPadding,endPadding)

        }

        dialogs()

    }
}