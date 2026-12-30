package com.mskd.flux.features.files.domain.datasource

import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.files.domain.model.ExternalSubtitle

interface FilesDataSource {
    suspend fun isAvailable() : Boolean
    fun contains(file: UserFile) : Boolean

    /**
     * Files of this Source. A global failure of the scan (the whole list cannot be read) must be signalled
     * by throwing [SourceScanFailedException], never by returning an empty list: an empty list means
     * "this Source has no files". One unreadable file is skipped silently.
     */
    suspend fun getFiles() : List<UserFile>
    suspend fun getSubtitlesFor(file: UserFile) : List<ExternalSubtitle>
}

/** The scan of a Source failed as a whole. The Source is an Unavailable source for the Sync. */
class SourceScanFailedException(message: String, cause: Throwable? = null) : Exception(message, cause)
