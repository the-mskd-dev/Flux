package com.mskd.flux.core

import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.core.model.artwork.Season
import com.mskd.flux.core.model.core.ImagesPaths
import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.sources.domain.model.UserFolder
import com.mskd.flux.mockups.MediaMockups
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeDatabaseRepository : DatabaseRepository {

    private val artworks = MutableStateFlow(MediaMockups.artworks)

    override suspend fun deleteMediasInFolder(folder: UserFolder) {}

    override fun flowArtworks(includePrivates: Boolean): Flow<List<Artwork>> {
        return artworks.map { list ->
            if (includePrivates) list
            else list.filter { !it.isPrivate }
        }
    }

    override fun flowPrivateArtworks(): Flow<List<Artwork>> {
        return artworks.map { list -> list.filter { it.isPrivate } }
    }

    override fun flowArtwork(artworkId: Long): Flow<Artwork?> {
        return artworks.map { list -> list.find { it.id == artworkId } }
    }

    override fun flowMedias(artworkId: Long): Flow<List<Media>> {
        return MutableStateFlow(MediaMockups.allMedias.filter { it.artworkId == artworkId })

    }

    override fun flowSeasons(artworkId: Long): Flow<List<Season>> {
        return MutableStateFlow(MediaMockups.seasons.filter { it.artworkId == artworkId })
    }

    override suspend fun getArtwork(artworkId: Long): Artwork? {
        return artworks.value.find { it.id == artworkId }
    }

    override suspend fun getArtworks(includePrivates: Boolean): List<Artwork> {
        return if (includePrivates) artworks.value
        else artworks.value.filter { !it.isPrivate }
    }

    override suspend fun getArtworks(artworkIds: List<Long>): List<Artwork> {
        return artworks.value.filter { artworkIds.contains(it.id) }
    }

    override suspend fun setArtworkCustomBackdrop(artworkId: Long, path: String?) {}

    override suspend fun setArtworkCustomPoster(artworkId: Long, path: String?) {}

    override suspend fun setArtworkCustomLogo(artworkId: Long, path: String?) {}

    override suspend fun clearCustomImages() {}

    override suspend fun setArtworkLogo(artworkId: Long, logoPath: String?) {}

    override suspend fun setArtworkShowLogo(artworkId: Long, showLogo: Boolean) {
        artworks.update { list ->
            list.map { if (it.id == artworkId) it.copy(showLogo = showLogo) else it }
        }
    }

    override suspend fun clearHiddenLogos() {
        artworks.update { list ->
            list.map { if (!it.showLogo) it.copy(showLogo = true) else it }
        }
    }

    override suspend fun setArtworkPrivate(artworkId: Long, isPrivate: Boolean) {}

    override suspend fun clearPrivateArtworks() {}

    override suspend fun getPrivateArtworkIds(): List<Long> {
        return artworks.value.filter { it.isPrivate }.map { it.id }
    }

    override suspend fun setNsfwArtworksPrivate() {}

    override suspend fun getNsfwArtworkIds(): List<Long> {
        return artworks.value.filter { it.nsfw }.map { it.id }
    }

    override suspend fun getManuallyIdentifiedMedias(): List<Media> {
        val artworkIds = artworks.value.filter { it.isManuallyIdentified }.map { it.id }
        return MediaMockups.allMedias.filter { it.artworkId in artworkIds }
    }

    override suspend fun clearManualIdentifications() {}

    override suspend fun getMedias(): List<Media> {
        return MediaMockups.allMedias
    }

    override suspend fun getMediasNotInFiles(files: List<UserFile>): List<Media> {
        return MediaMockups.allMedias.filter { e -> !files.contains(e.file) }
    }

    override suspend fun getNextEpisodeFor(episode: Episode): Episode? {
        val episodes = MediaMockups.episodes.filter { it.artworkId == episode.artworkId }
        return episodes.sortedWith(compareBy({ it.season }, { it.number }))
            .firstOrNull { it.season > episode.season || (it.season == episode.season && it.number > episode.number) }
    }

    override suspend fun getMovie(artworkId: Long): Movie? {
        return MediaMockups.movies.find { it.artworkId == artworkId }
    }

    override suspend fun getEpisodes(artworkId: Long): List<Episode> {
        return MediaMockups.episodes.filter { it.artworkId == artworkId }
    }

    override suspend fun getEpisodeCount(artworkId: Long): Int {
        return MediaMockups.episodes.count { it.artworkId == artworkId }
    }

    override suspend fun getEpisodeCountBySeason(
        artworkId: Long,
        season: Int
    ): Int {
        return MediaMockups.episodes.filter { it.artworkId == artworkId }.count { it.season == season }
    }

    override suspend fun getSeasons(artworkId: Long): List<Season> {
        return MediaMockups.seasons.filter { it.artworkId == artworkId }
    }

    override suspend fun getSeasons(): List<Season> {
        return MediaMockups.seasons
    }

    override suspend fun getUnknownMedias(): List<Episode> {
        return MediaMockups.unknowns
    }

    override suspend fun getAllImagesPaths(): ImagesPaths {
        return ImagesPaths()
    }

    override suspend fun updateRealPaths(files: List<UserFile>) {}

    override suspend fun saveArtworks(artworks: List<Artwork>, overrideLastModification: Boolean) {
        this.artworks.update { current ->
            val existing = current.associateBy { it.id }
            val savedById = artworks.associate { artwork ->
                val saved = existing[artwork.id]
                artwork.id to artwork.copy(
                    isPrivate = artwork.isPrivate || (saved?.isPrivate == true),
                    isManuallyIdentified = artwork.isManuallyIdentified || (saved?.isManuallyIdentified == true),
                    customBackdropPath = artwork.customBackdropPath ?: saved?.customBackdropPath,
                    customPosterPath = artwork.customPosterPath ?: saved?.customPosterPath,
                    customLogoPath = artwork.customLogoPath ?: saved?.customLogoPath,
                    showLogo = saved?.showLogo ?: artwork.showLogo,
                )
            }
            val updated = current.map { savedById[it.id] ?: it }
            val added = artworks.filter { it.id !in existing }.mapNotNull { savedById[it.id] }
            updated + added
        }
    }
    override suspend fun updateArtworksTranslations(artworks: List<Artwork>) {}
    override suspend fun saveMedias(medias: List<Media>) {}

    override suspend fun saveSyncedMedias(medias: List<Media>) {}

    override suspend fun saveSeasons(seasons: List<Season>) {}

    override suspend fun saveSyncedFolder(artwork: Artwork, seasons: List<Season>, medias: List<Media>, people: List<Person>) {}

    override suspend fun saveIdentifiedFolder(sourceArtworkId: Long, artwork: Artwork, seasons: List<Season>, medias: List<Media>, people: List<Person>) {}

    override suspend fun deleteArtworks(artworks: List<Artwork>) {}
    
    override suspend fun deleteMediasNotInFiles(files: List<UserFile>) {}

    override suspend fun deleteAll() {}
}