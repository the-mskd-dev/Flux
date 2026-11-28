package com.mskd.flux.model

import android.net.Uri
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.catalog.CatalogFolder
import com.mskd.flux.core.model.files.FileSource
import com.mskd.flux.core.model.files.UserFile
import com.mskd.flux.mockups.FilesMockups
import com.mskd.flux.utils.extensions.groupInFolders
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.unmockkStatic
import kotlin.time.Instant

class UserFileTest : FunSpec ({

    test("group files in folders") {

        val files = FilesMockups.mediaStoreFiles + FilesMockups.safFiles

        val folders = files.groupInFolders()
        val narutoFolder = folders.find { it.title == "naruto" }
        val oldHxHFolder = folders.find { it.title == "hunter x hunter" && it.year == 1999 }
        val newHxHFolder = folders.find { it.title == "hunter x hunter" && it.year == 2011 }

        folders.size shouldBe 5
        oldHxHFolder shouldNotBe null
        newHxHFolder shouldNotBe null
        narutoFolder?.files?.size shouldBe 4
    }

    test("UserFile properties") {

        val userFile = UserFile(
            name = "Naruto S01E01.mp4",
            addedDateTime = 1621814400000L, // 2021-05-24
            path = "file:///path/to/Naruto S01E01.mp4",
            source = FileSource.LOCAL
        )

        userFile.isEpisode shouldBe true
        userFile.season shouldBe 1
        userFile.episode shouldBe 1
        userFile.addedDate shouldBe Instant.fromEpochMilliseconds(1621814400000L)

        unmockkStatic(Uri::class)
    }

    test("CatalogFolder type resolver") {

        val episodeFile1 = UserFile(name = "Naruto S01E01.mp4", addedDateTime = 0L, path = "path")
        val episodeFile2 = UserFile("Naruto S01E02.mp4", 0L, "path")
        val movieFile1 = UserFile("Inception.mp4", 0L, "path")
        val movieFile2 = UserFile("Spider-man.mp4", 0L, "path")

        // Show folder
        val showFolder = CatalogFolder(title = "naruto", files = listOf(episodeFile1, episodeFile2))
        showFolder.type shouldBe ContentType.SHOW

        // Movie folder
        val movieFolder = CatalogFolder(title = "inception", files = listOf(movieFile1))
        movieFolder.type shouldBe ContentType.MOVIE

        // Mixed/multiple movies folder -> should be null type
        val mixedFolder = CatalogFolder(title = "mixed", files = listOf(movieFile1, movieFile2))
        mixedFolder.type shouldBe null

    }

})