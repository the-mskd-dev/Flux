package com.mskd.flux.core.database.data.repository

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.mskd.flux.core.database.data.FluxDatabase
import com.mskd.flux.core.database.data.dao.ArtworkDao
import com.mskd.flux.core.database.data.dao.MediasDao
import com.mskd.flux.core.database.data.dao.SeasonsDao
import com.mskd.flux.core.database.data.dao.WatchRecordDao
import com.mskd.flux.core.database.data.model.DefaultWatchRecordKeying
import com.mskd.flux.core.database.data.model.MediaEntity
import com.mskd.flux.core.database.data.model.WatchRecordEntity
import com.mskd.flux.core.database.data.model.WatchRecordKeying
import com.mskd.flux.core.database.data.mappers.toDomain
import com.mskd.flux.core.database.data.mappers.toEntity
import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.core.model.artwork.Season
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.core.ImagesPaths
import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.history.data.model.HistoryEntity
import com.mskd.flux.features.sources.domain.model.UserFolder
import com.mskd.flux.utils.extensions.sort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.mskd.flux.features.people.data.mapper.toEntity as toPersonEntity

class DatabaseRepositoryImpl(
    private val database: FluxDatabase,
    private val watchKeying: WatchRecordKeying = DefaultWatchRecordKeying,
) : DatabaseRepository {

    private val artworksDao: ArtworkDao = database.artworkDao()
    private val mediasDao: MediasDao = database.mediasDao()
    private val seasonsDao: SeasonsDao = database.seasonsDao()
    private val watchRecordDao: WatchRecordDao = database.watchRecordDao()

    override fun flowArtworks(includePrivates: Boolean): Flow<List<Artwork>> {
        return artworksDao.flowArtworks(includePrivates = includePrivates).map { entities -> entities.map { it.toDomain() } }
    }

    override fun flowPrivateArtworks(): Flow<List<Artwork>> {
        return artworksDao.flowPrivateArtworks().map { entities -> entities.map { it.toDomain() } }
    }

    override fun flowArtwork(artworkId: Long): Flow<Artwork?> {
        return artworksDao.flowArtwork(artworkId = artworkId).map { it?.toDomain() }
    }

    override fun flowMedias(artworkId: Long): Flow<List<Media>> {
        return mediasDao.flow(artworkId = artworkId).map { entities -> entities.map { it.toDomain() } }
    }

    override fun flowSeasons(artworkId: Long): Flow<List<Season>> {
        return seasonsDao.flow(artworkId = artworkId).map { entities ->  entities.map { it.toDomain() }.sortedBy { s -> s.season } }
    }

    /**
     * Progress recording: the Watch record is written with the Media, in one transaction so that a concurrent Sync
     * cannot interleave. The row keeps a copy so that reads and flows stay on `medias`.
     */
    override suspend fun saveMedias(medias: List<Media>) {
        if (medias.isEmpty()) return
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val entities = medias.map { it.toEntity() }
                mediasDao.insertOrUpdate(medias = entities)
                syncWatchRecords(entities = entities)
            }
        }
    }

    /**
     * Sync save, in one transaction: everything is read inside it, so the Watch records written at the end come from
     * the rows as they are then, never from a state read before a concurrent Progress recording.
     */
    override suspend fun saveSyncedMedias(medias: List<Media>) {
        if (medias.isEmpty()) return
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val entities = medias.map { it.toEntity() }
                val paths = entities.map { it.path }
                val previousByPath = mediasDao.findByPaths(paths = paths).associateBy { it.path }
                val previousKeyByPath = previousByPath.mapNotNull { (path, media) -> watchKeying.keyOf(media)?.let { path to it } }.toMap()

                mediasDao.upsertFromSync(medias = restoreWatchRecords(entities = entities, previousByPath = previousByPath))

                val saved = mediasDao.findByPaths(paths = paths)
                moveRekeyedWatchRecords(saved = saved, previousKeyByPath = previousKeyByPath)
                backfillWatchRecords(saved = saved)
            }
        }
    }

    /** A Media created by a Sync takes its Watch record, if there is one. A row already on its path keeps its own state (see MediasDao.upsertFromSync). */
    private suspend fun restoreWatchRecords(entities: List<MediaEntity>, previousByPath: Map<String, MediaEntity>): List<MediaEntity> {
        val missingKeys = entities
            .filter { it.path !in previousByPath }
            .mapNotNull { watchKeying.keyOf(it) }
            .distinct()
        if (missingKeys.isEmpty()) return entities

        val records = watchRecordDao.getByKeys(keys = missingKeys).associateBy { it.key }
        if (records.isEmpty()) return entities

        return entities.map { entity ->
            val record = records[watchKeying.keyOf(entity)]
            if (record != null && entity.path !in previousByPath) entity.copy(status = record.status, currentTime = record.currentTime) else entity
        }
    }

    /**
     * A Media whose key changed (Manual identification, Identification reset, renamed Unrecognized file) keeps its state
     * under its new key: the record of the old key moves with it, and none stays behind to come back later.
     */
    private suspend fun moveRekeyedWatchRecords(saved: List<MediaEntity>, previousKeyByPath: Map<String, String>) {
        val rekeyed = saved.filter { media ->
            val previousKey = previousKeyByPath[media.path]
            previousKey != null && previousKey != watchKeying.keyOf(media)
        }
        if (rekeyed.isEmpty()) return

        val newKeys = saved.mapNotNullTo(HashSet()) { watchKeying.keyOf(it) }
        val obsoleteKeys = rekeyed.mapNotNull { previousKeyByPath[it.path] }.filter { it !in newKeys }.distinct()
        if (obsoleteKeys.isNotEmpty()) watchRecordDao.deleteByKeys(keys = obsoleteKeys)
        syncWatchRecords(entities = rekeyed)
    }

    /** A Media that carries a state without a record gets one. */
    private suspend fun backfillWatchRecords(saved: List<MediaEntity>) {
        val records = saved.filter { it.hasWatchState() }.mapNotNull { it.toWatchRecord() }
        if (records.isNotEmpty()) watchRecordDao.upsert(records = records)
    }

    private suspend fun syncWatchRecords(entities: List<MediaEntity>) {
        val latestByKey = entities
            .mapNotNull { entity -> watchKeying.keyOf(entity)?.let { key -> key to entity } }
            .toMap()
        if (latestByKey.isEmpty()) return

        val toUpsert = latestByKey.values.filter { it.hasWatchState() }.mapNotNull { it.toWatchRecord() }
        val toDelete = latestByKey.filterValues { !it.hasWatchState() }.keys.toList()
        if (toUpsert.isNotEmpty()) watchRecordDao.upsert(records = toUpsert)
        if (toDelete.isNotEmpty()) watchRecordDao.deleteByKeys(keys = toDelete)
    }

    private fun MediaEntity.hasWatchState(): Boolean = status != Status.TO_WATCH || currentTime != 0L

    private fun MediaEntity.toWatchRecord(): WatchRecordEntity? =
        watchKeying.keyOf(this)?.let { WatchRecordEntity(key = it, status = status, currentTime = currentTime) }

    override suspend fun saveSeasons(seasons: List<Season>) {
        seasonsDao.insert(seasons.map { it.toEntity() })
    }

    override suspend fun saveSyncedFolder(artwork: Artwork, seasons: List<Season>, medias: List<Media>, people: List<Person>) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction { saveFolder(artwork = artwork, seasons = seasons, medias = medias, people = people) }
        }
    }

    override suspend fun saveIdentifiedFolder(
        sourceArtworkId: Long,
        artwork: Artwork,
        seasons: List<Season>,
        medias: List<Media>,
        people: List<Person>,
    ) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {

                val historyDao = database.historyDao()

                // Read before the save: the history entry is deleted with its Media by the cascade of its foreign key
                val sourceHistory = historyDao.get(artworkId = sourceArtworkId)
                val historyPath = sourceHistory?.let { entry ->
                    mediasDao.findByArtworkIds(artworkIds = listOf(sourceArtworkId)).find { it.id == entry.mediaId }?.path
                }

                // The episodes the chosen Show does not have are Unrecognized files: the Unknown Artwork must exist to show them
                if (medias.any { it.artworkId == Artwork.UNKNOWN_ID } && artworksDao.getArtwork(artworkId = Artwork.UNKNOWN_ID) == null) {
                    saveArtworks(listOf(Artwork.UNKNOWN))
                }

                saveFolder(artwork = artwork, seasons = seasons, medias = medias, people = people)

                // Read persisted isPrivate after saveFolder: an already-Private target only gets isPrivate = true inside saveArtworks
                if (artworksDao.getArtwork(artworkId = artwork.id)?.isPrivate == true) {
                    historyDao.delete(artworkId = artwork.id)
                } else if (sourceHistory != null && historyPath != null) {
                    val media = mediasDao.findByPaths(paths = listOf(historyPath)).find { it.artworkId == artwork.id }
                    val targetHistory = historyDao.get(artworkId = artwork.id)
                    if (media != null && (targetHistory == null || targetHistory.timestamp < sourceHistory.timestamp)) {
                        historyDao.upsert(entity = HistoryEntity(artworkId = artwork.id, mediaId = media.id, timestamp = sourceHistory.timestamp))
                    }
                }

                if (artworksDao.getArtwork(artworkId = sourceArtworkId) == null) {
                    database.personDao().delete(artworkId = sourceArtworkId)
                }

            }
        }
    }

    /** Must run in a transaction. */
    private suspend fun saveFolder(artwork: Artwork, seasons: List<Season>, medias: List<Media>, people: List<Person>) {
        // A renamed file keeps its path (MediaStore) but may now be another media: its previous one is replaced,
        // and is no Missing file, so the Artwork and Season it leaves empty must be cleaned here
        val previousByPath = mediasDao.findByPaths(paths = medias.map { it.file.path }).associateBy { it.path }
        val replacesMedias = medias.map { it.toEntity() }.any { media ->
            val previous = previousByPath[media.path] ?: return@any false
            previous.id != media.id || previous.artworkId != media.artworkId
        }
        saveArtworks(listOf(artwork))
        saveSeasons(seasons)
        saveSyncedMedias(medias)
        if (replacesMedias) {
            seasonsDao.deleteEmptySeasons()
            artworksDao.deleteEmptyArtworks()
        }
        if (people.isNotEmpty()) {
            // TMDB returns the whole credits: the ones it dropped must not stay
            database.personDao().apply {
                delete(artworkId = artwork.id)
                insert(people = people.map { it.toPersonEntity() })
            }
        }
    }

    override suspend fun getArtwork(artworkId: Long): Artwork? {
        return artworksDao.getArtwork(artworkId = artworkId)?.toDomain()
    }

    override suspend fun getArtworks(includePrivates: Boolean): List<Artwork> {
        return artworksDao.getArtworks(includePrivates = includePrivates).map { it.toDomain() }
    }

    override suspend fun getArtworks(artworkIds: List<Long>): List<Artwork> {
        return artworksDao.getArtworks(artworkIds = artworkIds).map { it.toDomain() }
    }

    override suspend fun setArtworkCustomBackdrop(artworkId: Long, path: String?) {
        artworksDao.setArtworkCustomBackdrop(artworkId = artworkId, path = path)
    }

    override suspend fun setArtworkCustomPoster(artworkId: Long, path: String?) {
        artworksDao.setArtworkCustomPoster(artworkId = artworkId, path = path)
    }

    override suspend fun setArtworkCustomLogo(artworkId: Long, path: String?) {
        artworksDao.setArtworkCustomLogo(artworkId = artworkId, path = path)
    }

    override suspend fun setArtworkLogo(artworkId: Long, logoPath: String?) {
        artworksDao.setArtworkLogo(artworkId = artworkId, logoPath = logoPath)
    }

    override suspend fun setArtworkShowLogo(artworkId: Long, showLogo: Boolean) {
        artworksDao.setArtworkShowLogo(artworkId = artworkId, showLogo = showLogo)
    }

    override suspend fun clearHiddenLogos() {
        artworksDao.clearHiddenLogos()
    }

    override suspend fun setArtworkPrivate(artworkId: Long, isPrivate: Boolean) {
        artworksDao.setArtworkPrivate(artworkId = artworkId, isPrivate = isPrivate)
    }

    override suspend fun clearPrivateArtworks() {
        artworksDao.clearPrivateArtworks()
    }

    override suspend fun getPrivateArtworkIds(): List<Long> {
        return artworksDao.getPrivateArtworkIds()
    }

    override suspend fun setNsfwArtworksPrivate() {
        artworksDao.setNsfwArtworksPrivate()
    }

    override suspend fun getNsfwArtworkIds(): List<Long> {
        return artworksDao.getNsfwArtworkIds()
    }

    override suspend fun saveArtworks(artworks: List<Artwork>, overrideLastModification: Boolean) {
        val privateIds = artworksDao.getPrivateArtworkIds().toSet()
        val manuallyIdentifiedIds = artworksDao.getManuallyIdentifiedArtworkIds().toSet()
        val existing = artworksDao.getArtworks(artworkIds = artworks.map { it.id }).associateBy { it.id }

        artworksDao.insertArtworks(artworks = artworks.map { artwork ->
            val entity = artwork.toEntity(overrideLastModification = overrideLastModification)
            entity.copy(
                isPrivate = artwork.isPrivate || artwork.id in privateIds,
                // A save never undoes a Manual identification: only an explicit clear of the marker does
                manuallyIdentified = artwork.isManuallyIdentified || artwork.id in manuallyIdentifiedIds,
                // Nor a Custom image: only an explicit clear does
                customBackdropPath = entity.customBackdropPath ?: existing[artwork.id]?.customBackdropPath,
                customPosterPath = entity.customPosterPath ?: existing[artwork.id]?.customPosterPath,
                customLogoPath = entity.customLogoPath ?: existing[artwork.id]?.customLogoPath,
                // Nor Logo visibility: only an explicit toggle or clear does
                showLogo = existing[artwork.id]?.showLogo ?: artwork.showLogo,
            )
        })
    }

    override suspend fun updateArtworksTranslations(artworks: List<Artwork>) {
        if (artworks.isEmpty()) return
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                artworks.forEach { artwork ->
                    artworksDao.updateArtworkTranslation(
                        artworkId = artwork.id,
                        title = artwork.title,
                        description = artwork.description,
                    )
                }
            }
        }
    }

    override suspend fun getMedias(): List<Media> {
        return mediasDao.getAll().map { it.toDomain() }
    }

    override suspend fun getMediasNotInFiles(files: List<UserFile>): List<Media> {
        return mediasDao.getMediasNotInFiles(fileNames =  files.map { it.name }).map { it.toDomain() }
    }

    override suspend fun getManuallyIdentifiedMedias(): List<Media> {
        return mediasDao.findByArtworkIds(artworkIds = artworksDao.getManuallyIdentifiedArtworkIds()).map { it.toDomain() }
    }

    override suspend fun clearManualIdentifications() {
        artworksDao.clearManualIdentifications()
    }

    override suspend fun clearCustomImages() {
        artworksDao.clearCustomImages()
    }

    override suspend fun getMovie(artworkId: Long): Movie? {
        return mediasDao.getForArtwork(artworkId = artworkId).find { it.type == ContentType.MOVIE }?.toDomain() as? Movie
    }

    override suspend fun getEpisodes(artworkId: Long): List<Episode> {
        return mediasDao.getForArtwork(artworkId = artworkId).mapNotNull { it.toDomain() as? Episode }.sort()
    }

    override suspend fun getNextEpisodeFor(episode: Episode): Episode? {
        return mediasDao.getNextEpisodeFor(
            artworkId = episode.artworkId,
            season = episode.season,
            number = episode.number
        )?.toDomain() as? Episode
    }

    override suspend fun getEpisodeCount(artworkId: Long): Int {
        return mediasDao.getEpisodeCountByArtworkId(artworkId = artworkId)
    }

    override suspend fun getEpisodeCountBySeason(artworkId: Long, season: Int): Int {
        return mediasDao.getEpisodeCountBySeason(artworkId = artworkId, season = season)
    }

    override suspend fun getSeasons(artworkId: Long): List<Season> {
        return seasonsDao.getForArtwork(artworkId).map { it.toDomain() }.sortedBy { it.season }
    }

    override suspend fun getSeasons(): List<Season> {
        return seasonsDao.getAll().map { it.toDomain() }
    }

    override suspend fun getUnknownMedias(): List<Episode> {
        return mediasDao.getUnknownMedias().mapNotNull { it.toDomain() as? Episode }
    }

    override suspend fun getAllImagesPaths(): ImagesPaths {
        val artworks = artworksDao.getArtworksImages()
        val medias = mediasDao.getMediasImages()
        val seasons = seasonsDao.getImages()

        val images = buildList {
            addAll(artworks.filter { it.imagePath.isNotBlank() }.map { it.imagePath })
            addAll(artworks.filter { it.bannerPath.isNotBlank() }.map { it.bannerPath })
            addAll(artworks.mapNotNull { it.customBackdropPath?.takeIf(String::isNotBlank) })
            addAll(artworks.mapNotNull { it.customPosterPath?.takeIf(String::isNotBlank) })
            addAll(medias.filter { it.isNotBlank() })
            addAll(seasons.filter { it.isNotBlank() })
        }

        return ImagesPaths(images = images, logos = artworks.flatMap { listOf(it.logoPath, it.customLogoPath) })
    }

    override suspend fun updateRealPaths(files: List<UserFile>) {
        mediasDao.updateRealPaths(files = files)
    }

    override suspend fun deleteArtworks(artworks: List<Artwork>) {
        val artworkIds = artworks.map { it.id }.distinct()
        if (artworkIds.isEmpty()) return

        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // Deliberate deletion: the records of the Missing files of these Artworks go too, and the Unknown Artwork has no shared prefix
                val keys = mediasDao.findByArtworkIds(artworkIds = artworkIds).mapNotNull { watchKeying.keyOf(it) }.distinct()
                if (keys.isNotEmpty()) watchRecordDao.deleteByKeys(keys = keys)
                artworkIds.mapNotNull { watchKeying.artworkKeyPrefix(it) }.forEach { watchRecordDao.deleteByKeyPrefix(prefix = it) }

                artworksDao.deleteArtworks(artworkIds = artworkIds)
                mediasDao.deleteMediasByArtworkIds(artworkIds = artworkIds)
                seasonsDao.deleteByArtworkIds(artworkIds = artworkIds)
            }
        }
    }

    suspend fun deleteMedias(medias: List<Media>) {

        // Delete movies
        medias.filterIsInstance<Movie>().let { movies ->
            mediasDao.deleteMediasByArtworkIds(movies.map { it.artworkId })
        }

        // Delete episodes
        medias.filterIsInstance<Episode>().let { episodes ->
            mediasDao.deleteEpisodesByIds(episodes.map { it.id })

        }

        seasonsDao.deleteEmptySeasons() // Delete empty seasons
        artworksDao.deleteEmptyArtworks() // Clean empty artworks
    }


    override suspend fun deleteMediasNotInFiles(files: List<UserFile>) {

        val existingPaths = files.mapTo(HashSet()) { it.path }
        deleteMedias(medias = getMedias().filter { it.file.path !in existingPaths })
    }

    override suspend fun deleteMediasInFolder(folder: UserFolder) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                // Removing a Source with its Media is deliberate: the Watch records of these Media go too
                val keys = mediasDao.findInFolder(folderPath = folder.path).mapNotNull { watchKeying.keyOf(it) }.distinct()
                if (keys.isNotEmpty()) watchRecordDao.deleteByKeys(keys = keys)
                mediasDao.deleteMediasInFolder(folderPath = folder.path)

                seasonsDao.deleteEmptySeasons()
                artworksDao.deleteEmptyArtworks()
            }
        }
    }

    override suspend fun deleteAll() {
        watchRecordDao.deleteAll()
        artworksDao.deleteAllArtworks()
        mediasDao.deleteAllMedias()
        seasonsDao.deleteAll()
    }
}