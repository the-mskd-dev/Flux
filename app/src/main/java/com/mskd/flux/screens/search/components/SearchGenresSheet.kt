package com.mskd.flux.screens.search.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import com.mskd.flux.core.model.artwork.Genre
import com.mskd.flux.features.search.presentation.SearchIntent
import com.mskd.flux.mockups.DetailsMockup
import com.mskd.flux.ui.FluxThemePreview
import com.mskd.flux.ui.components.items.CheckListItem
import com.mskd.flux.ui.modal.bottomSheet.FluxBottomSheet
import com.mskd.flux.ui.text.Text
import flux.shared.generated.resources.Res
import flux.shared.generated.resources.clear
import flux.shared.generated.resources.genres
import org.jetbrains.compose.resources.stringResource

@Composable
fun SearchGenresSheet(
    isVisible: Boolean,
    genres: List<Genre>,
    selectedGenreIds: List<Int>,
    sendIntent: (SearchIntent) -> Unit
) {

    val clearButtonAlpha by animateFloatAsState(if (selectedGenreIds.isEmpty()) 0f else 1f)

    FluxBottomSheet(
        isVisible = isVisible,
        title = stringResource(Res.string.genres),
        top = {
            TextButton(
                modifier = Modifier.alpha(clearButtonAlpha),
                onClick = { if (selectedGenreIds.isNotEmpty()) sendIntent(SearchIntent.ClearGenres) }
            ) {
                Text.Button.Default(text = stringResource(Res.string.clear))
            }
        },
        onDismiss = { sendIntent(SearchIntent.ShowGenresSelection(show = false)) },
    ) {

        genres.forEach { genre ->
            CheckListItem(
                selected = selectedGenreIds.contains(genre.id),
                text = genre.name,
                onClick = { sendIntent(SearchIntent.SelectGenre(genre = genre)) }
            )
        }

    }

}

@Preview
@Composable
fun CatalogViewModeSheet_Preview() {
    FluxThemePreview {
        SearchGenresSheet(
            isVisible = true,
            genres = DetailsMockup.allGenres.take(8),
            selectedGenreIds = DetailsMockup.allGenres.take(3).map { it.id },
            sendIntent = {}
        )
    }
}