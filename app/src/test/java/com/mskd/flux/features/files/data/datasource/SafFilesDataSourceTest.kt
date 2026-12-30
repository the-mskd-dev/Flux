package com.mskd.flux.features.files.data.datasource

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import com.mskd.flux.configs.fluxExtensions
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.features.files.domain.datasource.SourceScanFailedException
import com.mskd.flux.features.sources.domain.model.UserFolder
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll

class SafFilesDataSourceTest : FunSpec({

    fluxExtensions()

    lateinit var contentResolver: ContentResolver
    lateinit var dataSource: SafFilesDataSource

    val rootUri = mockk<Uri>(relaxed = true)
    val rootChildrenUri = mockk<Uri>(relaxed = true)
    val subChildrenUri = mockk<Uri>(relaxed = true)
    val fileDocUri = mockk<Uri>(relaxed = true)

    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
    )

    beforeTest {
        mockkStatic(Uri::class, DocumentsContract::class)
        every { Uri.parse(any()) } returns rootUri
        every { DocumentsContract.getTreeDocumentId(rootUri) } returns "root-id"
        every { DocumentsContract.buildChildDocumentsUriUsingTree(rootUri, "root-id") } returns rootChildrenUri
        every { DocumentsContract.buildChildDocumentsUriUsingTree(rootUri, "sub-id") } returns subChildrenUri
        every { DocumentsContract.buildDocumentUriUsingTree(rootUri, any()) } returns fileDocUri

        contentResolver = mockk(relaxed = true)
        val context = mockk<Context>(relaxed = true) {
            every { this@mockk.contentResolver } returns contentResolver
        }
        dataSource = SafFilesDataSource(
            context = context,
            folder = UserFolder(
                path = "content://com.android.externalstorage.documents/tree/primary%3AVideos",
                source = FileSource.SAF,
                isAvailable = true,
            ),
        )
    }

    afterTest {
        unmockkAll()
    }

    test("getFiles throws SourceScanFailedException when root query returns null cursor") {
        every { contentResolver.query(rootChildrenUri, any(), any(), any(), any()) } returns null

        shouldThrow<SourceScanFailedException> {
            dataSource.getFiles()
        }
    }

    test("getFiles throws SourceScanFailedException when subfolder query returns null cursor after reading root files") {
        val rootCursor = mockk<Cursor>(relaxed = true) {
            every { getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID) } returns 0
            every { getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME) } returns 1
            every { getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE) } returns 2
            every { getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED) } returns 3
            every { moveToNext() } returnsMany listOf(true, true, false)
            every { getString(0) } returnsMany listOf("file-1", "sub-id")
            every { getString(1) } returnsMany listOf("Movie (2024).mkv", "Season 1")
            every { getString(2) } returnsMany listOf("video/x-matroska", DocumentsContract.Document.MIME_TYPE_DIR)
            every { getLong(3) } returns 1_000L
        }
        every { contentResolver.query(rootChildrenUri, any(), any(), any(), any()) } returns rootCursor
        every { contentResolver.query(subChildrenUri, any(), any(), any(), any()) } returns null

        shouldThrow<SourceScanFailedException> {
            dataSource.getFiles()
        }
    }

    test("getFiles throws SourceScanFailedException when query throws SecurityException") {
        every { contentResolver.query(rootChildrenUri, any(), any(), any(), any()) } throws SecurityException("revoked")

        shouldThrow<SourceScanFailedException> {
            dataSource.getFiles()
        }
    }

})
