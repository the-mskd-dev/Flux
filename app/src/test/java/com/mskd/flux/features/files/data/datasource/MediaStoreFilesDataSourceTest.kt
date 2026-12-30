package com.mskd.flux.features.files.data.datasource

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.datastore.domain.UserDataStore
import com.mskd.flux.features.files.domain.datasource.SourceScanFailedException
import com.mskd.flux.system.Permission
import com.mskd.flux.system.PermissionsManager
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import java.io.File

class MediaStoreFilesDataSourceTest : FunSpec({

    fluxExtensions()

    lateinit var contentResolver: ContentResolver
    lateinit var permissionsManager: PermissionsManager
    lateinit var userDataStore: UserDataStore
    lateinit var dataSource: MediaStoreFilesDataSource

    beforeTest {
        mockkStatic(Environment::class, ContentUris::class)
        every { Environment.getExternalStoragePublicDirectory(any()) } returns File("nonexistent_test_dir")

        contentResolver = mockk(relaxed = true)
        permissionsManager = mockk(relaxed = true)
        userDataStore = mockk(relaxed = true) {
            coEvery { getSyncTime() } returns 0L
        }
        val context = mockk<Context>(relaxed = true) {
            every { this@mockk.contentResolver } returns contentResolver
        }
        dataSource = MediaStoreFilesDataSource(
            context = context,
            userDataStore = userDataStore,
            permissionsManager = permissionsManager,
        )
    }

    afterTest {
        unmockkAll()
    }

    test("isAvailable reflects STORAGE permission") {
        every { permissionsManager.isGranted(Permission.STORAGE) } returns true
        dataSource.isAvailable() shouldBe true

        every { permissionsManager.isGranted(Permission.STORAGE) } returns false
        dataSource.isAvailable() shouldBe false
    }

    test("getFiles throws SourceScanFailedException when query returns null cursor") {
        every { contentResolver.query(isNull(), any(), any(), any(), any()) } returns null
        every { contentResolver.query(any<Uri>(), any(), any(), any(), any()) } returns null

        shouldThrow<SourceScanFailedException> {
            dataSource.getFiles()
        }
    }

    test("getFiles throws SourceScanFailedException when query throws SecurityException") {
        every { contentResolver.query(isNull(), any(), any(), any(), any()) } throws SecurityException("denied")
        every { contentResolver.query(any<Uri>(), any(), any(), any(), any()) } throws SecurityException("denied")

        shouldThrow<SourceScanFailedException> {
            dataSource.getFiles()
        }
    }

    test("getFiles throws SourceScanFailedException when cursor fails mid-iteration") {
        val appendedUri = mockk<Uri>(relaxed = true)
        every { ContentUris.withAppendedId(isNull(), any()) } returns appendedUri
        every { ContentUris.withAppendedId(any<Uri>(), any()) } returns appendedUri

        val cursor = mockk<Cursor>(relaxed = true) {
            every { getColumnIndexOrThrow(MediaStore.Video.Media._ID) } returns 0
            every { getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME) } returns 1
            every { getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED) } returns 2
            every { getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH) } returns 3
            every { getLong(0) } returns 42L
            every { getString(1) } returns "Movie (2024).mkv"
            every { getLong(2) } returns 1_000L
            every { getString(3) } returns "Movies/"
            every { moveToNext() } returns true andThenThrows IllegalStateException("cursor died")
        }
        every { contentResolver.query(isNull(), any(), any(), any(), any()) } returns cursor
        every { contentResolver.query(any<Uri>(), any(), any(), any(), any()) } returns cursor

        shouldThrow<SourceScanFailedException> {
            dataSource.getFiles()
        }
    }

})
