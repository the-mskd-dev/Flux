package com.mskd.flux.core.database.data.model

import com.mskd.flux.core.model.artwork.Artwork

/**
 * How a Media is identified in the Watch records. The single place that knows the key format:
 * everything else treats the key as an opaque string.
 */
interface WatchRecordKeying {

    /** The key of [media], or null when its Watch record is not kept. */
    fun keyOf(media: MediaEntity): String?

}

/**
 * An identified Media is keyed on its Artwork and its Media identity, never on its file name.
 * A Media of the Unknown Artwork is keyed on its file name, never on its identity (derived from its path).
 * The two key formats cannot collide.
 */
object DefaultWatchRecordKeying : WatchRecordKeying {

    override fun keyOf(media: MediaEntity): String =
        if (media.artworkId == Artwork.UNKNOWN_ID) "$FILE_NAME_PREFIX${media.fileName}" else "${media.artworkId}:${media.id}"

    /** Same rule as the migration seed (MIGRATION_17_18), which writes it in SQL. */
    const val FILE_NAME_PREFIX = "file:"

}
