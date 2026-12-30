package com.mskd.flux.features.catalog.domain.sync.step

import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.features.catalog.domain.model.SyncType
import com.mskd.flux.features.catalog.domain.sync.SyncContext
import com.mskd.flux.features.catalog.domain.sync.SyncStep
import com.mskd.flux.report.Trace

/** Removes the Missing files right after the scan, whatever happens next. */
class MissingFilesStep(private val database: DatabaseRepository) : SyncStep {

    private companion object {
        const val TAG = "MissingFilesStep"
        const val MAX_LOGGED_PATHS = 20
    }

    override val syncTypes = setOf(SyncType.LIGHT, SyncType.FULL)

    override suspend fun units(context: SyncContext) = 1

    override suspend fun run(context: SyncContext) {
        val existing = context.scan.existingFiles(knownFiles = context.knownFiles)
        // Same rule as DatabaseRepository.deleteMediasNotInFiles: a file is identified by its path
        val existingPaths = existing.mapTo(HashSet()) { it.path }
        val removed = context.knownFiles.filter { it.path !in existingPaths }
        if (removed.isNotEmpty()) {
            val preview = removed.take(MAX_LOGGED_PATHS).joinToString { it.path }
            val suffix = if (removed.size > MAX_LOGGED_PATHS) ", ... (+${removed.size - MAX_LOGGED_PATHS} more)" else ""
            Trace.info(TAG, "Removing ${removed.size} Missing files: $preview$suffix")
        }
        database.deleteMediasNotInFiles(existing)
        context.progress.complete()
    }

}
