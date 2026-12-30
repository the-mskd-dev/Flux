package com.mskd.flux.features.player.domain.selection

/**
 * What a reload keeps of a Track, unlike its ID.
 *
 * @param label Name written in the file, null when it has none or the reader does not give it.
 * @param externalOrder Position of the external subtitle file, null for a Track embedded in the UserFile.
 */
data class TrackTraits(
    val language: String?,
    val label: String?,
    val externalOrder: Int? = null,
)

/** One Track among those of its type, described well enough to find it again. */
data class TrackIdentity(
    val traits: TrackTraits,
    /** Position among the embedded Tracks of the same language. */
    val rank: Int,
)

/** Identity of the Track at [index], in the list of all the Tracks of its type. */
fun List<TrackTraits>.identityOf(index: Int): TrackIdentity {
    val traits = this[index]
    val rank = take(index).count { it.isEmbeddedIn(traits.language) }
    return TrackIdentity(traits = traits, rank = rank)
}

/**
 * Index of the Track matching [identity] in the list of all the Tracks of its type, or null when
 * there is none. Matches on language, then label, then rank: the FFmpeg reader gives no label.
 */
fun List<TrackTraits>.indexMatching(identity: TrackIdentity): Int? {
    val (language, label, externalOrder) = identity.traits
    if (externalOrder != null) return indexOfFirst { it.externalOrder == externalOrder }.takeIf { it >= 0 }

    val sameLanguage = indices.filter { this[it].isEmbeddedIn(language) }
    val atRank = sameLanguage.getOrNull(identity.rank)
    if (atRank != null && this[atRank].label == label) return atRank

    val sameLabel = label?.let { sameLanguage.firstOrNull { this[it].label == label } }
    return sameLabel ?: atRank ?: sameLanguage.lastOrNull()
}

private fun TrackTraits.isEmbeddedIn(language: String?): Boolean =
    externalOrder == null && this.language.determined() == language.determined()

// An untagged Track is "und" for one reader and has no language for another
private fun String?.determined(): String? = this?.takeUnless { it.isBlank() || it == "und" }
