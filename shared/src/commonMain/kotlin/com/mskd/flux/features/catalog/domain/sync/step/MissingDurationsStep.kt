package com.mskd.flux.features.catalog.domain.sync.step

import com.mskd.flux.core.database.domain.repository.DatabaseRepository
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.features.catalog.domain.model.SyncType
import com.mskd.flux.features.catalog.domain.sync.SyncContext
import com.mskd.flux.features.catalog.domain.sync.SyncStep
import com.mskd.flux.features.files.domain.usecase.GetFileDurationUseCase
import com.mskd.flux.report.Trace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope

/**
 * Backfills the duration of already-known available Media whose duration is still missing (`<= 0L`),
 * such as short videos previously truncated to 0 minutes, without re-fetching TMDB data.
 */
class MissingDurationsStep(
    private val database: DatabaseRepository,
    private val getFileDurationUseCase: GetFileDurationUseCase,
) : SyncStep {

    private companion object { const val TAG = "MissingDurationsStep" }

    override val syncTypes = setOf(SyncType.LIGHT)

    override suspend fun units(context: SyncContext) = mediasWithoutDuration(context).size

    override suspend fun run(context: SyncContext) {

        val targets = mediasWithoutDuration(context)
        if (targets.isEmpty()) return

        val updated = supervisorScope {
            targets.map { media ->
                async(Dispatchers.IO) {
                    val result = try {
                        val duration = getFileDurationUseCase(file = media.file)
                        if (duration > 0L) media.withDuration(duration) else null
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Trace.error(TAG, "Fail to read the duration of ${media.file.name}", e)
                        null
                    }
                    context.progress.complete()
                    result
                }
            }.awaitAll().filterNotNull()
        }

        if (updated.isNotEmpty()) {
            database.saveSyncedMedias(updated)
        }

    }

    private suspend fun mediasWithoutDuration(context: SyncContext): List<Media> {
        val availablePaths = context.scan.files.map { it.path }.toSet()
        val fetchedPaths = context.filesToFetch.map { it.path }.toSet()
        return database.getMedias().filter {
            it.duration <= 0L && it.file.path in availablePaths && it.file.path !in fetchedPaths
        }
    }

    private fun Media.withDuration(duration: Long): Media = when (this) {
        is Episode -> copy(duration = duration)
        is Movie -> copy(duration = duration)
    }

}
