package com.mskd.flux.features.files.data.usecase

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.features.files.domain.usecase.GetFileDurationUseCase
import com.mskd.flux.report.Trace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidGetFileDurationUseCase(
    private val context: Context,
    private val createRetriever: () -> MediaMetadataRetriever = { MediaMetadataRetriever() },
) : GetFileDurationUseCase {

    override suspend fun invoke(file: UserFile): Long = withContext(Dispatchers.IO) {

        Trace.info(GetFileDurationUseCase.TAG, "Get duration for ${file.name}")

        val retriever = createRetriever()

        try {

            val duration = context.contentResolver.openAssetFileDescriptor(file.path.toUri(), "r")?.use { afd ->
                if (afd.startOffset == 0L && afd.length == AssetFileDescriptor.UNKNOWN_LENGTH) {
                    retriever.setDataSource(afd.fileDescriptor)
                } else {
                    retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } ?: 0L

            duration

        } catch (e: Exception) {

            Trace.error(GetFileDurationUseCase.TAG, "Fail to get duration for ${file.path}", e)
            0L

        } finally {

            retriever.release()

        }

    }

}