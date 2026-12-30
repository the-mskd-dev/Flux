package com.mskd.flux.core.model.artwork

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Represents an artwork (a movie or a show) as identified on TMDB, without its media.
 *
 * @property id Unique TMDB identifier of the artwork.
 * @property title Title of the artwork.
 * @property imagePath Path to the main image of the artwork.
 * @property bannerPath Path to the banner image of the artwork.
 * @property type Content type of the artwork, which can be a movie or a show.
 * @property logoPath Path to the Logo of the artwork: null when never searched, empty when TMDB has none.
 * @property isManuallyIdentified True when the user chose this Artwork for its Media (Manual identification).
 * @property customBackdropPath Backdrop chosen by the user in the Gallery (Custom image), null when none.
 * @property customLogoPath Logo chosen by the user in the Gallery (Custom image), stored apart from [logoPath], null when none.
 * @property customPosterPath Poster chosen by the user in the Gallery (Custom image), null when none.
 * @property showLogo Whether the header Logo/title is shown on Movie and Show pages; when false, it is omitted from the header (not replaced by title text) and remains accessible in the top bar on scroll.
 */
data class Artwork(
    val id: Long = 0,
    val title: String = "",
    val description: String = "",
    val imagePath: String = "",
    val bannerPath: String = "",
    val type: ContentType = ContentType.SHOW,
    val genreIds: ImmutableList<Int> = persistentListOf(),
    val isPrivate: Boolean = false,
    val nsfw: Boolean = false,
    val logoPath: String? = null,
    val isManuallyIdentified: Boolean = false,
    val customBackdropPath: String? = null,
    val customPosterPath: String? = null,
    val customLogoPath: String? = null,
    val showLogo: Boolean = true,

    val lastModification: Long? = null,
) {

    val isUnknown: Boolean get() = id == UNKNOWN_ID

    val infoUrl: String get() = when (type) {
        ContentType.MOVIE -> "https://www.themoviedb.org/movie/$id"
        ContentType.SHOW -> "https://www.themoviedb.org/tv/$id"
    }

    companion object {

        const val UNKNOWN_ID = -616L

        val UNKNOWN = Artwork(
            id = UNKNOWN_ID,
            title = "Others",
            type = ContentType.SHOW
        )

    }

}