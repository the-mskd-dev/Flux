package com.mskd.flux.features.artwork.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mskd.flux.core.model.artwork.ArtworkPageType
import com.mskd.flux.core.model.artwork.FullArtwork
import com.mskd.flux.features.artwork.ui.composables.ArtworkHeader
import com.mskd.flux.ui.Design
import com.mskd.flux.ui.bleedHorizontal
import com.mskd.flux.ui.components.FluxScaffold
import com.mskd.flux.ui.dimensions.rememberIsTwoPaneArtworkLayout
import com.mskd.flux.ui.dimensions.twoPaneArtworkHeaderWidth
import com.mskd.flux.ui.plus

@Composable
fun ArtworkScaffold(
    fullArtwork: FullArtwork,
    pageType: ArtworkPageType,
    posterPath: String? = null,
    topBarTitle: String? = null,
    onBack: () -> Unit,
    onImageClick: () -> Unit = {},
    topBarActions: @Composable (RowScope.() -> Unit),
    buttons: @Composable ((Modifier) -> Unit)? = null,
    content: LazyListScope.(isTwoPane: Boolean, startPadding: Dp, endPadding: Dp) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val isTwoPane = rememberIsTwoPaneArtworkLayout()
    val isTitleVisibleInHeader = pageType != ArtworkPageType.SEASON && !Design.global.oldBlurredHeader && fullArtwork.artwork.showLogo
    val showTopBarTitle = !isTwoPane || !isTitleVisibleInHeader
    val resolvedTitle = topBarTitle?.takeIf { it.isNotBlank() } ?: fullArtwork.artwork.title

    FluxScaffold(
        title = if (showTopBarTitle) resolvedTitle else null,
        animatedTitle = true,
        blurTopBar = showTopBarTitle,
        onBackTap = onBack,
        actions = topBarActions,
    ) { innerPadding ->
        val startPadding = innerPadding.calculateStartPadding(layoutDirection)
        val endPadding = innerPadding.calculateEndPadding(layoutDirection)

        if (isTwoPane) {
            Grid(
                modifier = Modifier.fillMaxSize(),
                config = {
                    val leftWidth = twoPaneArtworkHeaderWidth(
                        containerWidth = constraints.maxWidth.toDp(),
                        containerHeight = constraints.maxHeight.toDp(),
                    )
                    column(leftWidth)
                    // Use minmax(0.dp, 1.fr) so Grid skips intrinsic queries on SubcomposeLayout children (LazyColumn / BoxWithConstraints).
                    column(minmax(0.dp, 1.fr))
                    row(minmax(0.dp, 1.fr))
                },
            ) {
                ArtworkHeader(
                    modifier = Modifier.fillMaxSize(),
                    fullArtwork = fullArtwork,
                    posterPath = posterPath,
                    pageType = pageType,
                    isTwoPane = true,
                    onImageClick = onImageClick,
                    buttons = buttons,
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(Design.Space.large),
                        contentPadding = PaddingValues(
                            top = innerPadding.calculateTopPadding() + Design.Space.medium,
                            bottom = innerPadding.calculateBottomPadding() + Design.Space.medium,
                            start = Design.Space.medium,
                            end = endPadding + Design.Space.medium,
                        ),
                    ) {
                        content(true, 0.dp, endPadding)
                    }
                }
            }
        } else {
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
                        modifier = Modifier.bleedHorizontal(
                            start = startPadding,
                            end = endPadding,
                        ),
                        fullArtwork = fullArtwork,
                        posterPath = posterPath,
                        pageType = pageType,
                        isTwoPane = false,
                        onImageClick = onImageClick,
                        buttons = buttons,
                    )
                }

                content(false, startPadding, endPadding)
            }
        }
    }
}
