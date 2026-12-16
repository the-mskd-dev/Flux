package com.mskd.flux.features.files.data.usecase

import android.content.ContentResolver
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.core.model.files.UserFile
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import java.io.FileDescriptor

class AndroidGetFileDurationUseCaseTest : FunSpec({

    fluxExtensions()

    lateinit var context: Context
    lateinit var contentResolver: ContentResolver
    lateinit var retriever: MediaMetadataRetriever
    lateinit var useCase: AndroidGetFileDurationUseCase

    val sampleFile = UserFile(
        name = "PXL_20251025_114315184.VB-02.MAIN.mp4",
        addedDateTime = 0L,
        path = "content://media/external/video/media/7872",
        source = FileSource.LOCAL,
    )

    beforeTest {
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns mockk(relaxed = true)

        contentResolver = mockk(relaxed = true)
        context = mockk(relaxed = true) {
            every { this@mockk.contentResolver } returns contentResolver
        }
        retriever = mockk(relaxed = true)
        useCase = AndroidGetFileDurationUseCase(
            context = context,
            createRetriever = { retriever },
        )
    }

    afterTest {
        unmockkAll()
    }

    test("returns exact milliseconds for sub-minute, sub-second, and multi-minute videos") {
        val fd = FileDescriptor()
        val afd = mockk<AssetFileDescriptor>(relaxed = true) {
            every { fileDescriptor } returns fd
            every { startOffset } returns 0L
            every { length } returns 1024L
        }
        every { contentResolver.openAssetFileDescriptor(any(), "r") } returns afd

        every { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION) } returns "54550"
        useCase(sampleFile) shouldBe 54_550L

        every { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION) } returns "982"
        useCase(sampleFile) shouldBe 982L

        every { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION) } returns "634625"
        useCase(sampleFile) shouldBe 634_625L

        verify(exactly = 3) { retriever.setDataSource(fd, 0L, 1024L) }
    }

    test("falls back to single-argument setDataSource when AssetFileDescriptor length is unknown") {
        // Given
        val fd = FileDescriptor()
        val afd = mockk<AssetFileDescriptor>(relaxed = true) {
            every { fileDescriptor } returns fd
            every { startOffset } returns 0L
            every { length } returns AssetFileDescriptor.UNKNOWN_LENGTH
        }
        every { contentResolver.openAssetFileDescriptor(any(), "r") } returns afd
        every { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION) } returns "40128"

        // When
        val duration = useCase(sampleFile)

        // Then
        duration shouldBe 40_128L
        verify(exactly = 1) { retriever.setDataSource(fd) }
        verify(exactly = 0) { retriever.setDataSource(any<FileDescriptor>(), any<Long>(), any<Long>()) }
    }

    test("returns 0L when openAssetFileDescriptor returns null and still releases retriever") {
        every { contentResolver.openAssetFileDescriptor(any(), "r") } returns null

        useCase(sampleFile) shouldBe 0L
        verify(exactly = 1) { retriever.release() }
    }

    test("returns 0L when duration metadata is null or non-numeric") {
        val fd = FileDescriptor()
        val afd = mockk<AssetFileDescriptor>(relaxed = true) {
            every { fileDescriptor } returns fd
            every { startOffset } returns 0L
            every { length } returns 1024L
        }
        every { contentResolver.openAssetFileDescriptor(any(), "r") } returns afd

        every { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION) } returns null
        useCase(sampleFile) shouldBe 0L

        every { retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION) } returns "not-a-number"
        useCase(sampleFile) shouldBe 0L
    }

    test("returns 0L and releases retriever when setDataSource throws") {
        val fd = FileDescriptor()
        val afd = mockk<AssetFileDescriptor>(relaxed = true) {
            every { fileDescriptor } returns fd
            every { startOffset } returns 0L
            every { length } returns 1024L
        }
        every { contentResolver.openAssetFileDescriptor(any(), "r") } returns afd
        every { retriever.setDataSource(fd, 0L, 1024L) } throws RuntimeException("Corrupted file")

        useCase(sampleFile) shouldBe 0L
        verify(exactly = 1) { retriever.release() }
    }
})
