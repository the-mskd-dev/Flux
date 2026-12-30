package com.mskd.flux.core.model.artwork

/**
 * How the header of an Artwork page renders its Poster: full-bleed ([NORMAL]), or framed over a
 * blurred Poster background ([BLURRED]) when the user enabled the blurred header.
 * Applies to Movie, Show, and Season pages alike.
 */
enum class ArtworkHeaderMode {
    NORMAL,
    BLURRED;

    companion object {

        fun of(pageType: ArtworkPageType, blurredHeader: Boolean): ArtworkHeaderMode =
            if (blurredHeader) BLURRED else NORMAL

    }
}

/** Backdrop shown for the Artwork: the custom Backdrop when there is one, otherwise the TMDB Backdrop. */
val Artwork.shownBackdropPath: String get() = customBackdropPath ?: bannerPath

/** Poster shown for the Artwork, on its page and in the Catalog: the custom Poster when there is one, otherwise the TMDB Poster. */
val Artwork.shownPosterPath: String get() = customPosterPath ?: imagePath

/** Logo shown for the Artwork: the custom Logo when there is one, otherwise the automatic one (null: never searched, empty: none). */
val Artwork.shownLogoPath: String? get() = customLogoPath ?: logoPath

/** Path of the Artwork image shown by the header in [mode]: always the Poster (custom Poster when there is one, otherwise the TMDB Poster). */
fun Artwork.artworkImagePath(mode: ArtworkHeaderMode): String = shownPosterPath

/** Poster path shown by the header: [seasonPosterPath] when non-blank (Season page), otherwise [shownPosterPath]. */
fun Artwork.headerPosterPath(seasonPosterPath: String? = null): String =
    seasonPosterPath?.takeIf { it.isNotBlank() } ?: shownPosterPath
