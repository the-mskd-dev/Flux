package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.features.history.data.model.HistoryEntity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

/**
 * Behaviour of the Manual identification of a Show, observed through the Catalog in database.
 * See .scratch/manual-identification/specs.md.
 */
class ShowManualIdentificationBehaviourTest : FunSpec({

    lateinit var harness: SyncHarness

    val narutoShippuden = 31910L
    val pilot = 761472L
    val narutoShippudenS02E01 = 62092L
    val lostPagesS01E01 = 70011L
    val lostPagesS02E01 = 70021L
    val lostPages = Artwork(id = 990003, title = "Lost Pages", type = ContentType.SHOW)

    beforeTest { harness = SyncHarness() }
    afterTest { harness.close() }

    test("every episode of the Show is re-identified to the chosen Show, with its Seasons, and the old Show is deleted") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
        )
        harness.lightSync()

        // When
        val result = harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        result.getOrNull() shouldBe lostPages.id
        val artwork = harness.catalog.getArtworks(includePrivates = true).single()
        artwork.id shouldBe lostPages.id
        artwork.isManuallyIdentified shouldBe true
        harness.catalog.getSeasons().map { it.artworkId to it.season } shouldContainExactlyInAnyOrder listOf(lostPages.id to 1, lostPages.id to 2)
        harness.catalog.getEpisodes(artworkId = lostPages.id).map { it.file.name to it.title } shouldContainExactlyInAnyOrder listOf(
            "Naruto Shippuden S01E01.mkv" to "The Beginning",
            "Naruto Shippuden S01E02.mkv" to "The Missing Page",
            "Naruto Shippuden S02E01.mkv" to "The Next Chapter",
        )
        harness.catalog.getMedias().filterIsInstance<Episode>().all { it.artworkId == lostPages.id } shouldBe true

    }

    test("an episode that the chosen Show does not list in a Season it has is still attached to the chosen Show") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv"),
            harness.deviceFile("Naruto Shippuden S01E03.mkv"),
        )
        harness.lightSync()

        // When
        val result = harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        result.getOrNull() shouldBe lostPages.id
        harness.catalog.getEpisodes(artworkId = lostPages.id).map { it.file.name } shouldContainExactlyInAnyOrder listOf(
            "Naruto Shippuden S01E01.mkv",
            "Naruto Shippuden S01E02.mkv",
            "Naruto Shippuden S01E03.mkv",
        )
        harness.catalog.getUnknownMedias() shouldBe emptyList()

    }

    test("the episodes that the automatic identification left Unrecognized in a Season of the Show are attached to the chosen Show") {

        // Given: Naruto Shippūden lists only S01E01..E03, so S01E08 and S01E09 are saved as Unrecognized files
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S01E08.mkv"),
            harness.deviceFile("Naruto Shippuden S01E09.mkv"),
        )
        harness.lightSync()
        harness.catalog.getUnknownMedias().map { it.file.name } shouldContainExactlyInAnyOrder listOf("Naruto Shippuden S01E08.mkv", "Naruto Shippuden S01E09.mkv")

        // When
        val result = harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        result.getOrNull() shouldBe lostPages.id
        harness.catalog.getEpisodes(artworkId = lostPages.id).map { it.file.name } shouldContainExactlyInAnyOrder listOf(
            "Naruto Shippuden S01E01.mkv",
            "Naruto Shippuden S01E08.mkv",
            "Naruto Shippuden S01E09.mkv",
        )
        harness.catalog.getUnknownMedias() shouldBe emptyList()

    }

    test("an episode of a Season that the chosen Show does not have goes to the Unknown Artwork") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S03E01.mkv"),
        )
        harness.lightSync()

        // When
        val result = harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        result.getOrNull() shouldBe lostPages.id
        harness.catalog.getArtworks(includePrivates = true).map { it.id } shouldContainExactlyInAnyOrder listOf(lostPages.id, Artwork.UNKNOWN_ID)
        harness.catalog.getEpisodes(artworkId = lostPages.id).map { it.file.name } shouldBe listOf("Naruto Shippuden S01E01.mkv")
        harness.catalog.getUnknownMedias().map { it.file.name } shouldBe listOf("Naruto Shippuden S03E01.mkv")
        harness.catalog.getSeasons().map { it.artworkId to it.season } shouldBe listOf(lostPages.id to 1)

    }

    test("the episodes of a Season that fails are Failed files: they stay where they were, with their Status, and the others move") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
        )
        harness.lightSync()
        val failing = harness.catalog.getEpisodes(artworkId = narutoShippuden).single { it.season == 2 }
        harness.catalog.saveMedias(listOf(failing.copy(status = Status.WATCHED)))
        harness.tmdb.failEndpoint("tv/${lostPages.id}/season/2")

        // When
        val result = harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        result.getOrNull() shouldBe lostPages.id
        harness.catalog.getEpisodes(artworkId = lostPages.id).map { it.file.name } shouldBe listOf("Naruto Shippuden S01E01.mkv")
        val stayed = harness.catalog.getEpisodes(artworkId = narutoShippuden).single()
        stayed.file.name shouldBe "Naruto Shippuden S02E01.mkv"
        stayed.status shouldBe Status.WATCHED
        harness.catalog.getUnknownMedias() shouldBe emptyList()

    }

    test("when no Season of the chosen Show can be fetched, nothing changes") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
        )
        harness.lightSync()
        harness.history.upsert(HistoryEntity(artworkId = narutoShippuden, mediaId = pilot, timestamp = 1000L))
        harness.tmdb.cutNetwork()

        // When
        val result = harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        result.isFailure shouldBe true
        val artwork = harness.catalog.getArtworks(includePrivates = true).single()
        artwork.id shouldBe narutoShippuden
        artwork.isManuallyIdentified shouldBe false
        harness.catalog.getEpisodes(artworkId = narutoShippuden).map { it.file.name } shouldContainExactlyInAnyOrder listOf(
            "Naruto Shippuden S01E01.mkv",
            "Naruto Shippuden S02E01.mkv",
        )
        harness.history.getAll() shouldBe listOf(HistoryEntity(artworkId = narutoShippuden, mediaId = pilot, timestamp = 1000L))

    }

    test("the Status, the Progress and the History entry follow the episodes to the chosen Show") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
        )
        harness.lightSync()
        val episode = harness.catalog.getEpisodes(artworkId = narutoShippuden).single { it.season == 2 }
        harness.catalog.saveMedias(listOf(episode.copy(status = Status.IS_WATCHING, currentTime = 1234L)))
        harness.history.upsert(HistoryEntity(artworkId = narutoShippuden, mediaId = episode.id, timestamp = 1000L))

        // When
        harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        val moved = harness.catalog.getEpisodes(artworkId = lostPages.id).single { it.season == 2 }
        moved.id shouldBe lostPagesS02E01
        moved.status shouldBe Status.IS_WATCHING
        moved.currentTime shouldBe 1234L
        harness.history.getAll() shouldBe listOf(HistoryEntity(artworkId = lostPages.id, mediaId = lostPagesS02E01, timestamp = 1000L))
        harness.catalog.getArtwork(artworkId = lostPages.id)?.isPrivate shouldBe false

    }

    test("the private flag follows the episodes to the chosen Show without migrating any History entry") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
        )
        harness.lightSync()
        val episode = harness.catalog.getEpisodes(artworkId = narutoShippuden).single { it.season == 2 }
        harness.catalog.saveMedias(listOf(episode.copy(status = Status.IS_WATCHING, currentTime = 1234L)))
        harness.history.upsert(HistoryEntity(artworkId = narutoShippuden, mediaId = episode.id, timestamp = 1000L))
        harness.catalog.setArtworkPrivate(artworkId = narutoShippuden, isPrivate = true)

        // When
        harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        val moved = harness.catalog.getEpisodes(artworkId = lostPages.id).single { it.season == 2 }
        moved.id shouldBe lostPagesS02E01
        moved.status shouldBe Status.IS_WATCHING
        moved.currentTime shouldBe 1234L
        harness.catalog.getArtwork(artworkId = lostPages.id)?.isPrivate shouldBe true
        harness.history.getAll() shouldBe emptyList()

    }

    test("choosing a Show of the Catalog merges the Seasons and episodes into it, keeping the most recent history entry") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Lost Pages S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
        )
        harness.lightSync()
        harness.history.upsert(HistoryEntity(artworkId = lostPages.id, mediaId = lostPagesS01E01, timestamp = 1000L))
        harness.history.upsert(HistoryEntity(artworkId = narutoShippuden, mediaId = narutoShippudenS02E01, timestamp = 2000L))

        // When
        harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        val artwork = harness.catalog.getArtworks(includePrivates = true).single()
        artwork.id shouldBe lostPages.id
        artwork.isManuallyIdentified shouldBe true
        harness.catalog.getSeasons().map { it.artworkId to it.season } shouldContainExactlyInAnyOrder listOf(lostPages.id to 1, lostPages.id to 2)
        harness.catalog.getEpisodes(artworkId = lostPages.id).map { it.file.name } shouldContainExactlyInAnyOrder listOf(
            "Lost Pages S01E01.mkv",
            "Naruto Shippuden S01E02.mkv",
            "Naruto Shippuden S02E01.mkv",
        )
        harness.history.getAll() shouldBe listOf(HistoryEntity(artworkId = lostPages.id, mediaId = lostPagesS02E01, timestamp = 2000L))

    }

    test("on a merge, a more recent history entry of the chosen Show is kept") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Lost Pages S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
        )
        harness.lightSync()
        harness.history.upsert(HistoryEntity(artworkId = lostPages.id, mediaId = lostPagesS01E01, timestamp = 3000L))
        harness.history.upsert(HistoryEntity(artworkId = narutoShippuden, mediaId = narutoShippudenS02E01, timestamp = 2000L))

        // When
        harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        harness.history.getAll() shouldBe listOf(HistoryEntity(artworkId = lostPages.id, mediaId = lostPagesS01E01, timestamp = 3000L))

    }

    test("when no episode exists in the chosen Show, nothing changes") {

        // Given: Lost Pages has a Season 1, without a third episode, and no Season 3
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E03.mkv"),
            harness.deviceFile("Naruto Shippuden S03E54.mkv"),
        )
        harness.lightSync()

        // When
        val result = harness.identifyManually(artworkId = narutoShippuden, target = lostPages)

        // Then
        result.isFailure shouldBe true
        harness.catalog.getArtworks(includePrivates = true).map { it.id } shouldBe listOf(narutoShippuden)
        harness.catalog.getEpisodes(artworkId = narutoShippuden).map { it.file.name } shouldContainExactlyInAnyOrder listOf(
            "Naruto Shippuden S01E03.mkv",
            "Naruto Shippuden S03E54.mkv",
        )
        harness.catalog.getUnknownMedias() shouldBe emptyList()

    }

})
