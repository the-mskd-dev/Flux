package com.mskd.flux.features.files.data.usecase

import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.files.domain.datasource.FilesDataSource
import com.mskd.flux.features.files.domain.datasource.SourceScanFailedException
import com.mskd.flux.features.files.domain.model.SourcesScan
import com.mskd.flux.features.files.domain.usecase.ScanSourcesUseCase
import com.mskd.flux.features.sources.domain.provider.SourcesProvider
import com.mskd.flux.report.Trace
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class ScanSourcesUseCaseImpl(
    private val sourcesProvider: SourcesProvider
) : ScanSourcesUseCase {

    private companion object {
        const val TAG = "ScanSources"
    }

    override suspend fun invoke(): SourcesScan = coroutineScope {
        val scans = sourcesProvider.getSources()
            .map { source -> async { source to scan(source) } }
            .awaitAll()

        scans.forEach { (source, files) ->
            if (files == null) Trace.info(TAG, "Unavailable source ${source::class.simpleName}: its Media are kept")
            else Trace.info(TAG, "Source ${source::class.simpleName} returned ${files.size} files")
        }

        SourcesScan(
            files = scans.flatMap { it.second.orEmpty() }.distinctBy { it.path },
            unavailableSources = scans.filter { it.second == null }.map { it.first },
        )
    }

    /** The files of [source], or null when it is not available or its scan failed. */
    private suspend fun scan(source: FilesDataSource): List<UserFile>? {
        if (!source.isAvailable()) return null
        return try {
            source.getFiles()
        } catch (e: SourceScanFailedException) {
            Trace.error(TAG, "Scan failed for ${source::class.simpleName}", e)
            null
        }
    }
}
