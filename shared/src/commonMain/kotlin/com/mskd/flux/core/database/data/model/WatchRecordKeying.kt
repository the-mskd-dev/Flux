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

/** Identified Media are keyed on their Artwork and their Media identity. */
object IdentityWatchRecordKeying : WatchRecordKeying {

    override fun keyOf(media: MediaEntity): String? =
        if (media.artworkId == Artwork.UNKNOWN_ID) null else "${media.artworkId}:${media.id}"

}
