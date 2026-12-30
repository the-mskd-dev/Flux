package com.mskd.flux.core.database.domain.repository

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.core.model.artwork.Season
import com.mskd.flux.core.model.core.ImagesPaths
import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.sources.domain.model.UserFolder
import kotlinx.coroutines.flow.Flow

interface DatabaseRepository {

    // Flows
    fun flowArtworks(includePrivates: Boolean = false) : Flow<List<Artwork>>
    fun flowPrivateArtworks() : Flow<List<Artwork>>
    fun flowArtwork(artworkId: Long) : Flow<Artwork?>
    fun flowMedias(artworkId: Long): Flow<List<Media>>
    fun flowSeasons(artworkId: Long) : Flow<List<Season>>

    // Save
    suspend fun saveArtworks(artworks: List<Artwork>, overrideLastModification: Boolean = true)

    /** Updates only the title and description of the given Artworks in place, keeping user state, Logo and Cast/Crew. */
    suspend fun updateArtworksTranslations(artworks: List<Artwork>)

    suspend fun saveMedias(medias: List<Media>)

    /** Saves medias coming from TMDB: their user state (current time, status) is kept from the existing file path. */
    suspend fun saveSyncedMedias(medias: List<Media>)
    suspend fun saveSeasons(seasons: List<Season>)

    /** Saves an Artwork with its seasons, medias and people in a single transaction: a folder is never saved halfway. */
    suspend fun saveSyncedFolder(artwork: Artwork, seasons: List<Season>, medias: List<Media>, people: List<Person>)

    /**
     * Saves, like [saveSyncedFolder], the Media of [sourceArtworkId] re-identified to [artwork] by a Manual identification.
     * The history entry of the source Artwork follows its Media (on a merge, the most recent entry is kept), and the source
     * Artwork, left empty, is deleted with its people. The Custom image of the source Artwork does not follow; the one [artwork] had in the Catalog is kept.
     */
    suspend fun saveIdentifiedFolder(sourceArtworkId: Long, artwork: Artwork, seasons: List<Season>, medias: List<Media>, people: List<Person>)

    // Artworks
    suspend fun getArtwork(artworkId: Long) : Artwork?
    suspend fun getArtworks(includePrivates: Boolean = false) : List<Artwork>
    suspend fun getArtworks(artworkIds: List<Long>) : List<Artwork>

    /** Sets the custom Backdrop of the Artwork (Custom image), without rewriting the rest of it. */
    suspend fun setArtworkCustomBackdrop(artworkId: Long, path: String?)

    /** Sets the custom Poster of the Artwork (Custom image), without rewriting the rest of it. */
    suspend fun setArtworkCustomPoster(artworkId: Long, path: String?)

    /** Sets the custom Logo of the Artwork (Custom image), without rewriting the rest of it or its automatic Logo. */
    suspend fun setArtworkCustomLogo(artworkId: Long, path: String?)

    /** Clears the custom Backdrop, Poster and Logo of every Artwork: the TMDB images are shown again. */
    suspend fun clearCustomImages()

    /** Writes only the Logo path of the Artwork (see [Artwork.logoPath]): its other data and its user state are kept. */
    suspend fun setArtworkLogo(artworkId: Long, logoPath: String?)

    /** Sets whether the header Logo/title of the Artwork is shown; when false, it is omitted from the header (not replaced by title text) and remains accessible in the top bar on scroll. */
    suspend fun setArtworkShowLogo(artworkId: Long, showLogo: Boolean)

    /** Resets [Artwork.showLogo] to true for every Artwork whose header Logo/title was hidden (used by Full sync). */
    suspend fun clearHiddenLogos()

    // Privacy
    suspend fun setArtworkPrivate(artworkId: Long, isPrivate: Boolean)
    suspend fun clearPrivateArtworks()
    suspend fun getPrivateArtworkIds() : List<Long>
    suspend fun setNsfwArtworksPrivate()
    suspend fun getNsfwArtworkIds() : List<Long>

    // Medias
    suspend fun getMedias() : List<Media>
    suspend fun getMediasNotInFiles(files: List<UserFile>) : List<Media>
    suspend fun getNextEpisodeFor(episode: Episode) : Episode?

    /** The Media of the Artworks identified manually (Manual identification). */
    suspend fun getManuallyIdentifiedMedias() : List<Media>

    /** Forgets every Manual identification: the files are identified by name search again. */
    suspend fun clearManualIdentifications()

    // Movies
    suspend fun getMovie(artworkId: Long) : Movie?

    // Episodes
    suspend fun getEpisodes(artworkId: Long) : List<Episode>
    suspend fun getEpisodeCount(artworkId: Long): Int
    suspend fun getEpisodeCountBySeason(artworkId: Long, season: Int): Int

    // Seasons
    suspend fun getSeasons(artworkId: Long) : List<Season>
    suspend fun getSeasons() : List<Season>

    // Unknowns
    suspend fun getUnknownMedias() : List<Episode>

    // Images
    suspend fun getAllImagesPaths() : ImagesPaths

    // Update
    suspend fun updateRealPaths(files: List<UserFile>)

    // Delete
    suspend fun deleteArtworks(artworks: List<Artwork>)
    suspend fun deleteMediasNotInFiles(files: List<UserFile>)
    suspend fun deleteMediasInFolder(folder: UserFolder)
    suspend fun deleteAll()

}