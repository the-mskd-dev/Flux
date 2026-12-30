package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Status
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/**
 * A Media keeps its Status and Progress through the removal of its file as a Missing file,
 * even when the file comes back under another path. See ADR 0004.
 */
class WatchRecordBehaviourTest : FunSpec({

    lateinit var harness: SyncHarness

    beforeTest { harness = SyncHarness() }
    afterTest { harness.close() }

    fun Media.withWatch(status: Status, time: Long): Media = when (this) {
        is Movie -> copy(status = status, currentTime = time)
        is Episode -> copy(status = status, currentTime = time)
    }

    test("a Movie whose file returns under another path gets its Status and Progress back") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 7_000L) })

        // The file disappears from an available Source: it is a Missing file
        harness.deviceStorage.availableFiles = emptyList()
        harness.lightSync()
        harness.catalog.getMedias() shouldBe emptyList()

        // When the file comes back, its location has changed
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}2"))
        harness.lightSync()

        // Then
        val movie = harness.catalog.getMedias().single()
        movie.file.path shouldBe "${SyncHarness.DEVICE_ROOT}2"
        movie.status shouldBe Status.IS_WATCHING
        movie.currentTime shouldBe 7_000L

    }

    test("a Media of the Unknown Artwork whose file returns under another path gets its Status and Progress back") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Holidays in Brittany.mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.getMedias().single().artworkId shouldBe Artwork.UNKNOWN_ID
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 9_000L) })

        harness.deviceStorage.availableFiles = emptyList()
        harness.lightSync()
        harness.catalog.getMedias() shouldBe emptyList()

        // When
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Holidays in Brittany.mkv", path = "${SyncHarness.DEVICE_ROOT}2"))
        harness.lightSync()

        // Then
        val media = harness.catalog.getMedias().single()
        media.file.path shouldBe "${SyncHarness.DEVICE_ROOT}2"
        media.status shouldBe Status.IS_WATCHING
        media.currentTime shouldBe 9_000L

    }

    test("a Media of the Unknown Artwork never takes the Watch record of another file name") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Holidays in Brittany.mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 9_000L) })
        harness.deviceStorage.availableFiles = emptyList()
        harness.lightSync()

        // When
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Another clip.mkv", path = "${SyncHarness.DEVICE_ROOT}2"))
        harness.lightSync()

        // Then
        val media = harness.catalog.getMedias().single()
        media.status shouldBe Status.TO_WATCH
        media.currentTime shouldBe 0L

    }

    test("an Episode whose file returns under another path gets its Status back") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv", path = "${SyncHarness.DEVICE_ROOT}1"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv", path = "${SyncHarness.DEVICE_ROOT}2"),
        )
        harness.lightSync()
        harness.catalog.saveMedias(
            harness.catalog.getMedias().filterIsInstance<Episode>().filter { it.number == 1 }.map { it.withWatch(Status.WATCHED, 0L) }
        )

        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E02.mkv", path = "${SyncHarness.DEVICE_ROOT}2"))
        harness.lightSync()

        // When
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv", path = "${SyncHarness.DEVICE_ROOT}9"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv", path = "${SyncHarness.DEVICE_ROOT}2"),
        )
        harness.lightSync()

        // Then
        harness.catalog.getEpisodes(31910L).associate { it.number to it.status } shouldBe
            mapOf(1 to Status.WATCHED, 2 to Status.TO_WATCH)

    }

})
