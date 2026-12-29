package com.mskd.flux.features.player.data.source

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.text.TextUtils
import androidx.media3.common.MediaItem
import com.mskd.flux.features.player.data.recovery.ExtractionReader
import com.mskd.flux.features.player.data.recovery.startingVideoPipeline
import com.mskd.flux.features.player.domain.model.DecoderMode
import com.mskd.flux.features.player.domain.model.withFirst
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify

class PlaybackSourceCapabilitiesTest : FunSpec({

    lateinit var resolver: ContentResolver
    lateinit var context: Context
    lateinit var item: MediaItem

    beforeTest {
        // Media3 asks it about the MIME type, and the Android stub would answer "not empty" to null
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        // A SAF file: only its provider knows the container, and asking it blocks the main thread
        val uri = mockk<Uri>(relaxed = true) {
            every { scheme } returns "content"
            every { path } returns "/document/Movie.mkv"
            every { lastPathSegment } returns "Movie.mkv"
        }
        resolver = mockk { every { getType(uri) } returns "video/mp4" }
        context = mockk { every { contentResolver } returns resolver }
        item = MediaItem.Builder().setUri(uri).build()
    }

    afterTest {
        unmockkStatic(TextUtils::class)
    }

    test("an HW start does not ask the provider for the container type") {
        startingVideoPipeline(DecoderMode.entries, item.playbackSourceCapabilities(context))

        verify(exactly = 0) { resolver.getType(any()) }
    }

    test("an SW start reads an MP4 with Media3, from the type the provider gives") {
        val pipeline = startingVideoPipeline(DecoderMode.entries.withFirst(DecoderMode.SW), item.playbackSourceCapabilities(context))

        pipeline.reader shouldBe ExtractionReader.STANDARD
    }
})
