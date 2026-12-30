package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.ContentType
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.features.identification.domain.model.IdentificationSource
import com.mskd.flux.features.sources.domain.model.UserFolder
import com.mskd.flux.core.model.files.FileSource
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


    val yourName = 372058L
    val narutoShippuden = 31910L
    val forgottenTale = Artwork(id = 990002, title = "Forgotten Tale", type = ContentType.MOVIE)

    /** The file disappears from an available Source, then comes back under another path. */
    suspend fun missingThenBackUnder(name: String, path: String) {
        harness.deviceStorage.availableFiles = emptyList()
        harness.lightSync()
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile(name, path = path))
        harness.lightSync()
    }

    test("removing a Source with its Media forgets the Watch record of its Media") {

        // Given
        val root = "content://tree/custom"
        val source = harness.addCustomSource(root = root, files = listOf(harness.customFile(root, "Your Name (2016).mkv")))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 7_000L) })

        // When
        source.availableFiles = emptyList()
        harness.catalog.deleteMediasInFolder(UserFolder(path = root, source = FileSource.SAF))
        harness.catalog.getMedias() shouldBe emptyList()
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}2"))
        harness.lightSync()

        // Then
        val movie = harness.catalog.getMedias().single()
        movie.status shouldBe Status.TO_WATCH
        movie.currentTime shouldBe 0L

    }

    test("removing a Source keeps the Watch record of the Media of another Source") {

        // Given
        val root = "content://tree/custom"
        harness.addCustomSource(root = root, files = listOf(harness.customFile(root, "Holidays in Brittany.mkv")))
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 7_000L) })

        // When
        harness.catalog.deleteMediasInFolder(UserFolder(path = root, source = FileSource.SAF))
        missingThenBackUnder("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}2")

        // Then
        harness.catalog.getMedias().single { it.file.name.startsWith("Your Name") }.currentTime shouldBe 7_000L

    }

    test("deleting an Artwork forgets the Watch record of its Media, even of a Missing file") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv", path = "${SyncHarness.DEVICE_ROOT}1"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv", path = "${SyncHarness.DEVICE_ROOT}2"),
        )
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.WATCHED, 0L) })
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E02.mkv", path = "${SyncHarness.DEVICE_ROOT}2"))
        harness.lightSync()

        // When
        harness.catalog.deleteArtworks(listOf(harness.catalog.getArtwork(narutoShippuden)!!))
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv", path = "${SyncHarness.DEVICE_ROOT}8"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv", path = "${SyncHarness.DEVICE_ROOT}9"),
        )
        harness.lightSync()

        // Then
        harness.catalog.getEpisodes(narutoShippuden).associate { it.number to it.status } shouldBe
            mapOf(1 to Status.TO_WATCH, 2 to Status.TO_WATCH)

    }

    test("deleting an Artwork keeps the Watch record of another Artwork") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}1"),
            harness.deviceFile("Forgotten Tale (2015).mkv", path = "${SyncHarness.DEVICE_ROOT}2"),
        )
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 7_000L) })

        // When
        harness.catalog.deleteArtworks(listOf(harness.catalog.getArtwork(forgottenTale.id)!!))
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        missingThenBackUnder("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}3")

        // Then
        harness.catalog.getMedias().single().currentTime shouldBe 7_000L

    }

    test("a Manual identification moves the Watch record with the Media: the old identity is forgotten") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 1_234L) })

        // When
        harness.identifyManually(artworkId = yourName, target = forgottenTale).getOrThrow()
        harness.catalog.getMovie(forgottenTale.id)!!.currentTime shouldBe 1_234L
        missingThenBackUnder("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}2")

        // Then: the file is recognised as Your Name again, whose record was moved away
        val movie = harness.catalog.getMedias().single()
        movie.artworkId shouldBe yourName
        movie.status shouldBe Status.TO_WATCH
        movie.currentTime shouldBe 0L

    }

    test("a Manual identification keeps the Watch record of the new identity, which an Identification reset moves back") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 1_234L) })
        harness.identifyManually(artworkId = yourName, target = forgottenTale).getOrThrow()

        // When
        harness.fullSync()
        missingThenBackUnder("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}2")

        // Then
        val movie = harness.catalog.getMedias().single()
        movie.artworkId shouldBe yourName
        movie.status shouldBe Status.IS_WATCHING
        movie.currentTime shouldBe 1_234L

    }

    test("an Unrecognized file keeps its Watch record through a Manual identification and an Identification reset, and no stale one is left") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Mystery Clip.mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        val unknown = harness.catalog.getUnknownMedias().single()
        harness.catalog.saveMedias(listOf(unknown.copy(status = Status.IS_WATCHING, currentTime = 1_234L)))

        // When it moves to a recognised Artwork, the user starts the Movie over, and an Identification reset brings it back
        harness.identifyManually(source = IdentificationSource.UnknownMedia(media = unknown), target = forgottenTale).getOrThrow()
        harness.catalog.getMovie(forgottenTale.id)!!.currentTime shouldBe 1_234L
        harness.catalog.saveMedias(listOf(harness.catalog.getMovie(forgottenTale.id)!!.copy(status = Status.TO_WATCH, currentTime = 0L)))
        harness.fullSync()
        harness.catalog.getUnknownMedias().single().currentTime shouldBe 0L
        missingThenBackUnder("Mystery Clip.mkv", path = "${SyncHarness.DEVICE_ROOT}2")

        // Then
        val media = harness.catalog.getMedias().single()
        media.artworkId shouldBe Artwork.UNKNOWN_ID
        media.status shouldBe Status.TO_WATCH
        media.currentTime shouldBe 0L

    }

    test("renaming an Unrecognized file on the same path moves its Watch record to the new name: the old name is forgotten") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Mystery Clip.mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 4_000L) })

        // When the file is renamed and keeps its path
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Renamed Clip.mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.getMedias().single().currentTime shouldBe 4_000L

        // Then the old name no longer gives anything back to a file of that name...
        missingThenBackUnder("Mystery Clip.mkv", path = "${SyncHarness.DEVICE_ROOT}2")
        harness.catalog.getMedias().single().currentTime shouldBe 0L

        // ...and the new name keeps its record
        missingThenBackUnder("Renamed Clip.mkv", path = "${SyncHarness.DEVICE_ROOT}3")
        harness.catalog.getMedias().single().currentTime shouldBe 4_000L

    }

    test("resetting a Media to TO_WATCH at 0 deletes its Watch record") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv", path = "${SyncHarness.DEVICE_ROOT}1"))
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.IS_WATCHING, 7_000L) })
        harness.watchRecords.getByKeys(listOf("$yourName:$yourName")).size shouldBe 1

        // When
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withWatch(Status.TO_WATCH, 0L) })

        // Then
        harness.watchRecords.getByKeys(listOf("$yourName:$yourName")) shouldBe emptyList()

    }

})
