package com.mskd.flux.features.catalog.domain.sync.step

import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.features.catalog.domain.model.SyncType
import com.mskd.flux.features.catalog.domain.sync.SyncContext
import com.mskd.flux.features.catalog.domain.sync.SyncStep

/**
 * Clears the user choices that a Full sync resets, before the catalog step and in a Full sync only:
 * - every Manual identification: every file is then identified by the TMDB ID in its name again, or else by name
 *   search. Status and Progress are kept by the save, by path;
 * - every Custom image: the TMDB Backdrop, Poster and Logo are shown again;
 * - every hidden Logo: Logos are shown again on Artwork pages.
 */
class UserChoicesResetStep(private val database: DatabaseRepository) : SyncStep {

    override val syncTypes = setOf(SyncType.FULL)

    override suspend fun units(context: SyncContext) = 1

    override suspend fun run(context: SyncContext) {
        database.clearManualIdentifications()
        database.clearCustomImages()
        database.clearHiddenLogos()
        context.progress.complete()
    }

}
