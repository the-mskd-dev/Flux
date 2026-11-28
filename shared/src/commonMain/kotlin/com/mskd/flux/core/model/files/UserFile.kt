package com.mskd.flux.core.model.files

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class UserFile(
    val name: String,
    val addedDateTime: Long = 0L,
    val path: String,
    val realPath: String = "",
    val source: FileSource = FileSource.LOCAL,
    val parentDocId: String? = null
) {

    val nameProperties: FileProperties by lazy {
        FilePropertiesParser.parse(name = name, realPath = realPath)
    }

    val isEpisode: Boolean
        get() = nameProperties.season != null && nameProperties.episode != null

    val season: Int?
        get() = nameProperties.season

    val episode: Int?
        get() = nameProperties.episode

    val addedDate: Instant
        get() = Instant.fromEpochMilliseconds(addedDateTime)

}

enum class FileSource {
    LOCAL, SAF,
}

data class FileProperties(
    val title: String,
    val year: Int? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val tmdbId: Long? = null,
)
