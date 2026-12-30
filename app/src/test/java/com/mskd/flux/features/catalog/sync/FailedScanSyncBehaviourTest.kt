package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Status
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

/** A Source that cannot be read is an Unavailable source: a Light sync keeps its Media and their Progress. */
class FailedScanSyncBehaviourTest : FunSpec({

    lateinit var harness: SyncHarness

    beforeTest { harness = SyncHarness() }
    afterTest { harness.close() }

    test("a Source whose scan fails keeps all its Media with their Status and Progress after a Light sync") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.lightSync()
        val movie = harness.catalog.getMedias().filterIsInstance<Movie>().single()
        harness.catalog.saveMedias(listOf(movie.copy(status = Status.IS_WATCHING, currentTime = 1234L)))

        // When
        harness.deviceStorage.scanFails = true
        harness.lightSync()

        // Then
        harness.catalog.getMedias().map { it.file.name } shouldContainExactlyInAnyOrder
            listOf("Your Name (2016).mkv", "Naruto Shippuden S01E01.mkv")
        val kept = harness.catalog.getMedias().first { it.file.name.startsWith("Your Name") }
        kept.status shouldBe Status.IS_WATCHING
        kept.currentTime shouldBe 1234L

    }

    test("a Missing file of an available Source is still removed while another Source scan fails") {

        // Given
        val folderFile = harness.customFile("content://folder", "Your Name (2016).mkv")
        val folder = harness.addCustomSource(root = "content://folder", files = listOf(folderFile))
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E01.mkv"))
        harness.lightSync()

        // When
        folder.availableFiles = emptyList()
        harness.deviceStorage.scanFails = true
        harness.lightSync()

        // Then
        harness.catalog.getMedias().map { it.file.name } shouldBe listOf("Naruto Shippuden S01E01.mkv")

    }

})
