package com.mskd.flux.features.player.data.source

import android.content.Context
import android.os.Bundle
import android.webkit.MimeTypeMap
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp4.Mp4Extractor
import com.mskd.flux.features.player.data.recovery.PlaybackSourceCapabilities
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.toStoredOrder
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegMediaSourceFactory
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.FfmpegSubtitleExtractorsFactory
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.SubtitleRenderingMode
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.withFfmpegSubtitles

internal const val EXTRA_FFMPEG_EXTRACTION = "com.mskd.flux.FFMPEG_EXTRACTION"
private const val EXTRA_DECODER_ORDER = "com.mskd.flux.DECODER_ORDER"

@OptIn(UnstableApi::class)
internal fun MediaItem.usesFfmpegExtraction(): Boolean {
    val config = localConfiguration ?: return false
    val enabled = mediaMetadata.extras?.getBoolean(EXTRA_FFMPEG_EXTRACTION, false) == true
    return enabled &&
        config.drmConfiguration == null &&
        Util.inferContentType(config.uri, config.mimeType) == C.CONTENT_TYPE_OTHER
}

/** The Decoder order when this item was sent to the player: a later change does not update it. */
internal fun MediaItem.decoderOrder(): List<DecoderMode> =
    DecoderMode.orderFrom(mediaMetadata.extras?.getString(EXTRA_DECODER_ORDER))

internal fun MediaItem.withDecoderOrder(order: List<DecoderMode>): MediaItem =
    withExtras { putString(EXTRA_DECODER_ORDER, order.toStoredOrder()) }

internal fun MediaItem.withFfmpegExtraction(enabled: Boolean): MediaItem =
    withExtras { putBoolean(EXTRA_FFMPEG_EXTRACTION, enabled) }

private fun MediaItem.withExtras(put: Bundle.() -> Unit): MediaItem {
    val extrasCopy = mediaMetadata.extras?.let(::Bundle) ?: Bundle()
    extrasCopy.put()
    val updatedMetadata = mediaMetadata.buildUpon()
        .setExtras(extrasCopy)
        .build()
    return buildUpon()
        .setMediaMetadata(updatedMetadata)
        .build()
}

@OptIn(UnstableApi::class)
fun MediaItem.playbackSourceCapabilities(
    context: Context,
    isSoftwareDecoderAvailable: Boolean = true,
): PlaybackSourceCapabilities {
    val config = localConfiguration ?: return PlaybackSourceCapabilities(
        isClearProgressive = false,
        isSoftwareDecoderAvailable = isSoftwareDecoderAvailable,
    )
    val isClearProgressive = config.drmConfiguration == null &&
        Util.inferContentType(config.uri, config.mimeType) == C.CONTENT_TYPE_OTHER

    return PlaybackSourceCapabilities(
        isClearProgressive = isClearProgressive,
        isSoftwareDecoderAvailable = isSoftwareDecoderAvailable,
        prefersStandardReaderForSoftware = {
            val mimeType = containerMimeType(context)?.lowercase()
            mimeType == "video/mp4" || mimeType == "video/webm"
        },
    )
}

private fun MediaItem.containerMimeType(context: Context): String? {
    val config = localConfiguration ?: return null
    config.mimeType?.let { return it }
    if (config.uri.scheme == "content") {
        runCatching { context.contentResolver.getType(config.uri) }.getOrNull()?.let { return it }
    }
    val extension = config.uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
    if (extension.isBlank()) return null
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
}

/**
 * Routes clear progressive items flagged for FFmpeg extraction to NextLib's [FfmpegMediaSourceFactory]
 * with native FFmpeg/libass subtitle rendering, and delegates all other items to Media3's
 * [DefaultMediaSourceFactory] with [FfmpegSubtitleExtractorsFactory].
 */
@UnstableApi
internal class PlaybackMediaSourceFactory(
    dataSourceFactory: DataSource.Factory,
) : MediaSource.Factory {

    private val standardFactory: MediaSource.Factory = DefaultMediaSourceFactory(
        dataSourceFactory,
        FfmpegSubtitleExtractorsFactory(
            delegate = DefaultExtractorsFactory()
                .setMp4ExtractorFlags(Mp4Extractor.FLAG_WORKAROUND_IGNORE_EDIT_LISTS),
        ),
    ).withFfmpegSubtitles(dataSourceFactory)

    private val ffmpegFactory = FfmpegMediaSourceFactory(dataSourceFactory)

    override fun setDrmSessionManagerProvider(drmSessionManagerProvider: DrmSessionManagerProvider): MediaSource.Factory =
        apply { standardFactory.setDrmSessionManagerProvider(drmSessionManagerProvider) }

    override fun setLoadErrorHandlingPolicy(loadErrorHandlingPolicy: LoadErrorHandlingPolicy): MediaSource.Factory =
        apply { standardFactory.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy) }

    override fun getSupportedTypes(): IntArray = standardFactory.supportedTypes

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        if (mediaItem.usesFfmpegExtraction()) {
            return ffmpegFactory.createMediaSource(
                item = mediaItem,
                subtitleRenderingMode = SubtitleRenderingMode.FFMPEG,
            )
        }
        return standardFactory.createMediaSource(mediaItem)
    }
}
