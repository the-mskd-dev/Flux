package com.mskd.flux.core.database.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mskd.flux.core.database.data.model.ArtworkEntity
import com.mskd.flux.core.database.data.model.projections.ArtworkImagesProjection
import kotlinx.coroutines.flow.Flow

@Dao
interface ArtworkDao {

//region Insert

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtworks(artworks: List<ArtworkEntity>)

//endregion

//region Flow

    @Query("SELECT * FROM artworks WHERE (:includePrivates = 1 OR isPrivate = 0)")
    fun flowArtworks(includePrivates: Boolean = false) : Flow<List<ArtworkEntity>>

    @Query("SELECT * FROM artworks WHERE isPrivate = 1")
    fun flowPrivateArtworks() : Flow<List<ArtworkEntity>>

    @Query("SELECT * FROM artworks WHERE id = :artworkId")
    fun flowArtwork(artworkId: Long) : Flow<ArtworkEntity?>

//endregion

//region Get

    @Query("SELECT * FROM artworks WHERE id = :artworkId")
    suspend fun getArtwork(artworkId: Long) : ArtworkEntity?

    @Query("SELECT * FROM artworks WHERE (:includePrivates = 1 OR isPrivate = 0)")
    suspend fun getArtworks(includePrivates: Boolean = false) : List<ArtworkEntity>

    @Query("SELECT * FROM artworks WHERE id IN (:artworkIds)")
    suspend fun getArtworks(artworkIds: List<Long>) : List<ArtworkEntity>

//endregion

//region Private

    @Query("UPDATE artworks SET isPrivate = :isPrivate WHERE id = :artworkId")
    suspend fun setArtworkPrivate(artworkId: Long, isPrivate: Boolean)

    @Query("UPDATE artworks SET isPrivate = 0 WHERE isPrivate = 1")
    suspend fun clearPrivateArtworks()

    @Query("SELECT id FROM artworks WHERE isPrivate = 1")
    suspend fun getPrivateArtworkIds() : List<Long>

    @Query("SELECT id FROM artworks WHERE manuallyIdentified = 1")
    suspend fun getManuallyIdentifiedArtworkIds() : List<Long>

    @Query("UPDATE artworks SET manuallyIdentified = 0 WHERE manuallyIdentified = 1")
    suspend fun clearManualIdentifications()

    @Query("UPDATE artworks SET isPrivate = 1 WHERE nsfw = 1")
    suspend fun setNsfwArtworksPrivate()

    @Query("SELECT id FROM artworks WHERE nsfw = 1")
    suspend fun getNsfwArtworkIds() : List<Long>

//endregion

//region Logo

    @Query("UPDATE artworks SET logoPath = :logoPath WHERE id = :artworkId")
    suspend fun setArtworkLogo(artworkId: Long, logoPath: String?)

    @Query("UPDATE artworks SET showLogo = :showLogo WHERE id = :artworkId")
    suspend fun setArtworkShowLogo(artworkId: Long, showLogo: Boolean)

    @Query("UPDATE artworks SET showLogo = 1 WHERE showLogo = 0")
    suspend fun clearHiddenLogos()

//endregion

//region Translation

    @Query("UPDATE artworks SET title = :title, description = :description WHERE id = :artworkId")
    suspend fun updateArtworkTranslation(artworkId: Long, title: String, description: String)

//endregion

//region Custom image

    @Query("UPDATE artworks SET customBackdropPath = :path WHERE id = :artworkId")
    suspend fun setArtworkCustomBackdrop(artworkId: Long, path: String?)

    @Query("UPDATE artworks SET customPosterPath = :path WHERE id = :artworkId")
    suspend fun setArtworkCustomPoster(artworkId: Long, path: String?)

    @Query("UPDATE artworks SET customLogoPath = :path WHERE id = :artworkId")
    suspend fun setArtworkCustomLogo(artworkId: Long, path: String?)

    @Query("UPDATE artworks SET customBackdropPath = NULL, customPosterPath = NULL, customLogoPath = NULL WHERE customBackdropPath IS NOT NULL OR customPosterPath IS NOT NULL OR customLogoPath IS NOT NULL")
    suspend fun clearCustomImages()

//endregion

//region Delete

    @Query("DELETE FROM artworks WHERE id IN (:artworkIds)")
    suspend fun deleteArtworks(artworkIds: List<Long>)

    @Query("""
        DELETE FROM artworks
        WHERE id NOT IN (
            SELECT DISTINCT artworkId FROM medias
        )
    """)
    suspend fun deleteEmptyArtworks()

    @Query("DELETE FROM artworks")
    suspend fun deleteAllArtworks()

//endregion

//region Images

    @Query("SELECT imagePath, bannerPath, logoPath, customBackdropPath, customPosterPath, customLogoPath FROM artworks")
    suspend fun getArtworksImages() : List<ArtworkImagesProjection>

//endregion

}