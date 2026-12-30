package com.mskd.flux.core.database.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mskd.flux.core.model.artwork.Status

/**
 * Status and Progress of a Media, kept outside the `medias` row so that they survive the removal of a Missing file.
 * The [key] is built by [WatchRecordKeying].
 */
@Entity(tableName = "watch_records")
data class WatchRecordEntity(
    @PrimaryKey val key: String,
    val status: Status,
    val currentTime: Long,
)
