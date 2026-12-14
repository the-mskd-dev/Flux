package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.Episode
import com.mskd.flux.core.model.artwork.Media
import com.mskd.flux.core.model.artwork.Movie
import com.mskd.flux.core.model.artwork.Person
import com.mskd.flux.core.model.artwork.PersonType
import com.mskd.flux.core.model.artwork.Status
import com.mskd.flux.core.model.language.Language
import com.mskd.flux.core.network.tmdb.data.TMDB_MAX_REQUESTS
import com.mskd.flux.features.catalog.domain.model.SyncState
import com.mskd.flux.features.catalog.domain.model.SyncType
import com.mskd.flux.features.history.data.model.HistoryEntity
import com.mskd.flux.utils.extensions.minToMs
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds
import io.kotest.matchers.longs.shouldBeGreaterThan as shouldBeGreaterThanLong

/**
 * Behaviour of the Synchro, observed through the Catalogue in database, the successive Synchro
 * states and the TMDB calls. See docs/specs/sync-catalog.md.
 */
class SyncCatalogBehaviourTest : FunSpec({

    lateinit var harness: SyncHarness

    beforeTest { harness = SyncHarness() }
    afterTest { harness.close() }

    test("the first Synchro fetches and saves every file of the Sources") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv"),
        )

        // When
        harness.lightSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Naruto Shippūden")
        harness.catalog.getSeasons().map { it.title } shouldContainExactlyInAnyOrder listOf("S1 • Kazekage Rescue")
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Homecoming", "The Akatsuki Makes Its Move")
        harness.catalog.getMedias().filterIsInstance<Movie>().single().duration shouldBe 106.minToMs
        harness.catalog.getMedias().filterIsInstance<Episode>().map { it.artworkId }.distinct() shouldBe listOf(31910L)

    }

    test("a light sync only fetches the new files") {

        // Given
        harness.settings.setDataLanguage(Language.FRENCH)
        val yourName = harness.deviceFile("Your Name (2016).mkv")
        harness.deviceStorage.availableFiles = listOf(yourName)
        harness.lightSync()

        harness.deviceStorage.availableFiles = listOf(yourName, harness.deviceFile("Naruto Shippuden S01E01.mkv"))
        harness.tmdb.resetCalls()

        // When
        harness.lightSync()

        // Then
        harness.tmdb.callCount("search/movie") shouldBe 0
        harness.tmdb.callCount("movie/{id}") shouldBe 0
        harness.tmdb.callCount("search/tv") shouldBe 1
        harness.tmdb.callCount("tv/{id}/season/{season}") shouldBeInRange  1..2
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Naruto Shippūden")
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Homecoming")

    }

    test("a Synchro complète fetches every file again and refreshes the genres") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        harness.tmdb.resetCalls()

        // When
        harness.fullSync()

        // Then
        harness.tmdb.callCount("search/movie") shouldBe 1
        harness.tmdb.callCount("movie/{id}") shouldBe 1
        harness.tmdb.callCount("genre/movie/list") shouldBe 1
        harness.tmdb.callCount("genre/tv/list") shouldBe 1
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.")

    }

    test("a file that TMDB cannot identify is saved as a Fichier non reconnu and is not fetched again") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Holidays in Brittany.mkv"))

        // When
        harness.lightSync()
        harness.tmdb.resetCalls()
        harness.lightSync()

        // Then
        val media = harness.catalog.getMedias().single()
        media.shouldBeInstanceOf<Episode>()
        media.artworkId shouldBe Artwork.UNKNOWN_ID
        media.file.name shouldBe "Holidays in Brittany.mkv"
        harness.tmdb.callCount("search/{type}") shouldBe 0

    }

    test("a file whose search fails because of the network is not saved and is fetched again by the next light sync") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.tmdb.cutNetwork()

        // When
        harness.lightSync()

        // Then
        harness.catalog.getMedias() shouldBe emptyList()
        harness.catalog.getArtworks(includePrivates = true) shouldBe emptyList()
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 1)

        // When
        harness.tmdb.restoreNetwork()
        harness.lightSync()

        // Then
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.")
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)

    }

    test("a file is a Fichier en échec, not a Fichier non reconnu, when no TMDB token is available") {

        // Given
        harness.close()
        harness = SyncHarness(tmdbToken = "")
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))

        // When
        harness.lightSync()

        // Then
        harness.catalog.getMedias() shouldBe emptyList()
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 1)

    }

    test("a failure while fetching the details of one Artwork does not prevent the others from being saved") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.tmdb.failEndpoint("movie/{id}")

        // When
        harness.lightSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Naruto Shippūden")
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Homecoming")
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 1)

    }

    test("a failure while reading the duration of a Média does not prevent the others from being saved") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv"),
        )
        harness.unreadableDurations += "Naruto Shippuden S01E01.mkv"

        // When
        harness.lightSync()

        // Then
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Homecoming", "The Akatsuki Makes Its Move")

    }

    test("the state goes from Idle to Syncing and back to Idle") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))

        // When
        harness.lightSync()

        // Then
        harness.states.first() shouldBe SyncState.Idle()
        harness.states.filterIsInstance<SyncState.Syncing>().map { it.type }.distinct() shouldBe listOf(SyncType.LIGHT)
        harness.states.last() shouldBe SyncState.Idle()

    }

    test("a light sync requested during a Synchro complète is ignored") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.tmdb.pause()
        harness.requestFullSync()

        // When
        harness.requestLightSync()
        harness.tmdb.resume()
        harness.awaitIdle()

        // Then
        harness.states.filterIsInstance<SyncState.Syncing>().map { it.type }.distinct() shouldBe listOf(SyncType.FULL)
        harness.tmdb.callCount("genre/movie/list") shouldBe 1
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.")

    }

    test("a Synchro complète requested during a light sync replaces it") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.tmdb.pause()
        harness.requestLightSync()

        // When
        harness.requestFullSync()
        harness.tmdb.resume()
        harness.awaitIdle()

        // Then
        harness.states.filterIsInstance<SyncState.Syncing>().map { it.type }.distinct() shouldBe listOf(SyncType.LIGHT, SyncType.FULL)
        harness.tmdb.callCount("genre/movie/list") shouldBe 1
        // The cancelled light sync never got further than its search
        harness.tmdb.callCount("movie/{id}") shouldBe 1
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.")

    }

    test("an Artwork privé stays private after a Synchro complète") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.lightSync()
        harness.catalog.setArtworkPrivate(artworkId = 372058L, isPrivate = true)

        // When
        harness.fullSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).associate { it.title to it.isPrivate } shouldBe mapOf(
            "Your Name." to true,
            "Naruto Shippūden" to false,
        )

    }

    test("the playback progress and the status of a Média are kept after a light sync and a Synchro complète") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.lightSync()
        harness.catalog.saveMedias(harness.catalog.getMedias().map { it.withProgress(time = 5_000L, status = Status.IS_WATCHING) })

        // When
        harness.deviceStorage.availableFiles += harness.deviceFile("Naruto Shippuden S01E02.mkv")
        harness.lightSync()
        val afterLight = harness.catalog.getMedias().filter { it.title != "The Akatsuki Makes Its Move" }
        harness.fullSync()

        // Then
        afterLight.map { it.currentTime to it.status }.distinct() shouldBe listOf(5_000L to Status.IS_WATCHING)
        harness.catalog.getMedias().filter { it.title != "The Akatsuki Makes Its Move" }
            .map { it.currentTime to it.status }.distinct() shouldBe listOf(5_000L to Status.IS_WATCHING)

    }

    test("the playback progress follows the file when a Synchro complète attaches it to another Artwork") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        val movie = harness.catalog.getMedias().single() as Movie
        // The file was previously identified as another Artwork
        harness.catalog.saveMedias(listOf(movie.copy(artworkId = 999L, currentTime = 7_000L, status = Status.IS_WATCHING)))

        // When
        harness.fullSync()

        // Then
        val result = harness.catalog.getMedias().single()
        result.artworkId shouldBe 372058L
        result.currentTime shouldBe 7_000L
        result.status shouldBe Status.IS_WATCHING

    }

    test("an Artwork left without Média by a renamed file attached to another Artwork is deleted") {

        // Given
        val path = "${SyncHarness.DEVICE_ROOT}42"
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E01.mkv", path = path))
        harness.lightSync()

        // When
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Forgotten Tale {tmdb-990002}.mkv", path = path))
        harness.lightSync()

        // Then
        harness.catalog.getMedias().map { it.title } shouldBe listOf("Forgotten Tale")
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldBe listOf("Forgotten Tale")
        harness.catalog.getSeasons() shouldBe emptyList()

    }

    test("NSFW Artworks are moved to the private folder when it includes them") {

        // Given
        harness.privateFolder.setEnabled(true)
        harness.privateFolder.setIncludeNsfw(true)
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Forbidden Film (2020).mkv"),
        )

        // When
        harness.lightSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).associate { it.title to it.isPrivate } shouldBe mapOf(
            "Your Name." to false,
            "Forbidden Film" to true,
        )

    }

    test("NSFW Artworks marked private by a Sync are removed from History") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Forbidden Film (2020).mkv"),
        )
        harness.lightSync()

        val medias = harness.catalog.getMedias()
        val yourName = medias.first { it.title == "Your Name." }
        val forbidden = medias.first { it.title == "Forbidden Film" }
        harness.history.upsert(HistoryEntity(artworkId = yourName.artworkId, mediaId = yourName.mediaId, timestamp = 1_000L))
        harness.history.upsert(HistoryEntity(artworkId = forbidden.artworkId, mediaId = forbidden.mediaId, timestamp = 2_000L))

        harness.privateFolder.setEnabled(true)
        harness.privateFolder.setIncludeNsfw(true)

        // When
        harness.lightSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).associate { it.title to it.isPrivate } shouldBe mapOf(
            "Your Name." to false,
            "Forbidden Film" to true,
        )
        harness.history.getAll().map { it.artworkId } shouldBe listOf(yourName.artworkId)

    }

    test("a Fichier manquant of an available Source is deleted by a light sync") {

        // Given
        val yourName = harness.deviceFile("Your Name (2016).mkv")
        val pilot = harness.deviceFile("Naruto Shippuden S01E01.mkv")
        harness.deviceStorage.availableFiles = listOf(yourName, pilot)
        harness.lightSync()

        // When
        harness.deviceStorage.availableFiles = listOf(yourName)
        harness.lightSync()

        // Then
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.")
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.")
        harness.catalog.getSeasons() shouldBe emptyList()

    }

    test("a Fichier manquant of an available Source is deleted by a Synchro complète") {

        // Given
        val yourName = harness.deviceFile("Your Name (2016).mkv")
        val pilot = harness.deviceFile("Naruto Shippuden S01E01.mkv")
        harness.deviceStorage.availableFiles = listOf(yourName, pilot)
        harness.lightSync()

        // When
        harness.deviceStorage.availableFiles = listOf(pilot)
        harness.fullSync()

        // Then
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Homecoming")
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Naruto Shippūden")

    }

    test("the files of a Source indisponible are kept by a light sync") {

        // Given
        val root = "content://custom/tree/sd"
        val pilot = harness.customFile(root, "Naruto Shippuden S01E01.mkv")
        val source = harness.addCustomSource(root = root, files = listOf(pilot))
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()

        // When
        source.available = false
        harness.deviceStorage.availableFiles = emptyList()
        harness.lightSync()

        // Then
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Homecoming")
        harness.catalog.getSeasons().map { it.title } shouldContainExactlyInAnyOrder listOf("S1 • Kazekage Rescue")

    }

    test("the files of a Source indisponible are kept by a Synchro complète") {

        // Given
        val root = "content://custom/tree/sd"
        val pilot = harness.customFile(root, "Naruto Shippuden S01E01.mkv")
        val source = harness.addCustomSource(root = root, files = listOf(pilot))
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()

        // When
        source.available = false
        harness.fullSync()

        // Then
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Homecoming")
        harness.catalog.getSeasons().map { it.title } shouldContainExactlyInAnyOrder listOf("S1 • Kazekage Rescue")
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Naruto Shippūden")

    }

    test("the progress never goes backwards and only reaches 100 % when the Synchro ends") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
            harness.deviceFile("Naruto Shippuden S01E02.mkv"),
            harness.deviceFile("Naruto Shippuden S02E01.mkv"),
            harness.deviceFile("Holidays in Brittany.mkv"),
        )

        // When
        harness.fullSync()

        // Then
        val progresses = harness.states.filterIsInstance<SyncState.Syncing>().map { it.progress }
        progresses.zipWithNext().all { (previous, next) -> next >= previous } shouldBe true
        progresses.distinct().size shouldBeGreaterThan 1
        progresses.dropLast(1).all { it < 1f } shouldBe true
        harness.states.last().shouldBeInstanceOf<SyncState.Idle>()

    }

    test("a new movie costs exactly one search and one details call") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))

        // When
        harness.lightSync()

        // Then
        harness.tmdb.callCount("search/movie") shouldBe 1
        harness.tmdb.callCount("movie/{id}") shouldBe 1
        harness.tmdb.totalCallCount shouldBe 2

    }

    test("a new show costs a single show details call and no separate translation call") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E01.mkv"))

        // When
        harness.lightSync()

        // Then
        harness.tmdb.callCount("tv/{id}") shouldBe 1
        harness.tmdb.callCount("tv/{id}/translations") shouldBe 0
        harness.tmdb.callCount("tv/{id}/credits") shouldBe 0

    }

    test("an empty title and description in the user language are completed by English") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Forgotten Tale (2015).mkv"))

        // When
        harness.lightSync()

        // Then
        val artwork = harness.catalog.getArtworks(includePrivates = true).single()
        artwork.title shouldBe "Forgotten Tale"
        artwork.description shouldBe "A tale nobody translated."
        val movie = harness.catalog.getMedias().single()
        movie.title shouldBe "Forgotten Tale"
        movie.description shouldBe "A tale nobody translated."
        harness.tmdb.callCount("movie/{id}/translations") shouldBe 0

    }

    test("a season costs two season calls, in the user language and in English, and no translation call per episode") {

        // Given
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Lost Pages S01E01.mkv"),
            harness.deviceFile("Lost Pages S01E02.mkv"),
        )

        // When
        harness.lightSync()

        // Then
        harness.tmdb.callCount("tv/{id}/season/{season}") shouldBe 2
        harness.tmdb.callCount("tv/{id}/season/{season}/translations") shouldBe 0
        harness.tmdb.callCount("tv/{id}/season/{season}/episode/{episode}") shouldBe 0
        harness.tmdb.callCount("tv/{id}/season/{season}/episode/{episode}/translations") shouldBe 0

    }

    test("an episode without title or description in the user language gets the English ones and a translated episode keeps its own") {

        // Given
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Lost Pages S01E01.mkv"),
            harness.deviceFile("Lost Pages S01E02.mkv"),
        )

        // When
        harness.lightSync()

        // Then
        val episodes = harness.catalog.getMedias().filterIsInstance<Episode>().associateBy { it.number }
        episodes.getValue(1).title shouldBe "Le début"
        episodes.getValue(1).description shouldBe "Le premier épisode."
        episodes.getValue(2).title shouldBe "The Missing Page"
        episodes.getValue(2).description shouldBe "The second episode."
        harness.catalog.getSeasons().single().title shouldBe "Saison 1"

    }

    test("a failure of the English season call keeps the data in the user language") {

        // Given
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Lost Pages S01E01.mkv"),
            harness.deviceFile("Lost Pages S01E02.mkv"),
        )
        harness.tmdb.failEndpoint("tv/{id}/season/{season}", language = "en")

        // When
        harness.lightSync()

        // Then
        val episodes = harness.catalog.getMedias().filterIsInstance<Episode>().associateBy { it.number }
        episodes.keys shouldBe setOf(1, 2)
        episodes.getValue(1).title shouldBe "Le début"
        episodes.getValue(2).title shouldBe ""
        harness.catalog.getSeasons().single().title shouldBe "Saison 1"
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)
        harness.tmdb.callCount("tv/{id}/season/{season}/episode/{episode}/translations") shouldBe 0

    }

    test("the credits of new Artworks are in database at the end of the Synchro without a separate credits call") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )

        // When
        harness.lightSync()

        // Then
        harness.people.flowPeople(artworkId = 372058L).first().map { it.name } shouldContainExactlyInAnyOrder listOf("Ryunosuke Kamiki", "Mone Kamishiraishi", "Ryo Narita", "Aoi Yuki", "Masanori Yumiya", "Shinichirou Inoue")
        harness.people.flowPeople(artworkId = 31910L).first().map { it.name } shouldContainExactlyInAnyOrder listOf("Junko Takeuchi", "Noriaki Sugiyama", "Chie Nakamura", "Kazuhiko Inoue", "Makoto Hijikata", "Shigenori Takada")
        harness.tmdb.callCount("movie/{id}/credits") shouldBe 0
        harness.tmdb.callCount("tv/{id}/credits") shouldBe 0

    }

    test("the credits that TMDB no longer returns are removed by the next Synchro of the Artwork") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        harness.people.savePeople(
            listOf(Person(id = 1, creditId = "stale", artworkId = 372058L, name = "Former Actor", profilePath = null, role = "Cobb", type = PersonType.CAST))
        )

        // When
        harness.fullSync()

        // Then
        harness.people.flowPeople(artworkId = 372058L).first().map { it.name } shouldContainExactlyInAnyOrder listOf("Ryunosuke Kamiki", "Mone Kamishiraishi", "Ryo Narita", "Aoi Yuki", "Masanori Yumiya", "Shinichirou Inoue")

    }

    test("the Synchro time and the version code are saved even when there is no new file") {

        // When
        harness.lightSync()

        // Then
        harness.user.getSyncTime() shouldBeGreaterThanLong 0L
        harness.user.getVersionCode() shouldBe 1

    }

    test("an Artwork is saved as soon as its folder is fetched, before the end of the Synchro") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.tmdb.pause("tv/{id}/season/{season}")

        // When
        harness.requestLightSync()

        // Then
        withTimeout(10.seconds) {
            while (harness.catalog.getArtworks(includePrivates = true).isEmpty()) delay(10)
        }
        harness.states.last().shouldBeInstanceOf<SyncState.Syncing>()
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldBe listOf("Your Name.")
        harness.catalog.getMedias().map { it.title } shouldBe listOf("Your Name.")

        harness.tmdb.resume()
        harness.awaitIdle()
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Naruto Shippūden")

    }

    test("the folders already saved are kept when a Synchro complète cancels a light sync") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.tmdb.pause("tv/{id}/season/{season}")
        harness.requestLightSync()
        withTimeout(10.seconds) {
            while (harness.catalog.getArtworks(includePrivates = true).isEmpty()) delay(10)
        }

        // When
        harness.requestFullSync()
        harness.tmdb.resume()
        harness.awaitIdle()

        // Then
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Naruto Shippūden")
        harness.catalog.getMedias().map { it.title } shouldContainExactlyInAnyOrder listOf("Your Name.", "Homecoming")

    }

    test("a Fichier manquant is deleted even if the rest of the Synchro does not end") {

        // Given
        val yourName = harness.deviceFile("Your Name (2016).mkv")
        harness.deviceStorage.availableFiles = listOf(yourName)
        harness.lightSync()

        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E01.mkv"))
        harness.tmdb.pause()

        // When
        harness.requestLightSync()

        // Then
        withTimeout(10.seconds) {
            while (harness.catalog.getArtworks(includePrivates = true).isNotEmpty()) delay(10)
        }
        harness.catalog.getMedias() shouldBe emptyList()

        harness.tmdb.resume()
        harness.awaitIdle()

    }

    test("a large Catalogue never has more TMDB calls in flight than the limit") {

        // Given
        harness.deviceStorage.availableFiles = (1..300).map { harness.deviceFile("Movie $it (2000).mkv") }
        harness.tmdb.latencyMillis = 5

        // When
        harness.lightSync()

        // Then
        harness.tmdb.callCount("search/movie") shouldBe 300
        harness.tmdb.maxInFlight shouldBeLessThanOrEqual TMDB_MAX_REQUESTS

    }

    test("the two requests of a Saison are bounded by the limit, each one taking a place") {

        // Given
        harness.close()
        harness = SyncHarness(tmdbMaxRequests = 1)
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E01.mkv"))
        harness.tmdb.latencyMillis = 20

        // When
        harness.lightSync()

        // Then
        harness.tmdb.callCount("tv/{id}/season/{season}") shouldBe 2
        harness.tmdb.maxInFlight shouldBe 1

    }

    test("the retries after a 429 response stay under the limit") {

        // Given
        harness.close()
        harness = SyncHarness(tmdbMaxRequests = 1)
        harness.tmdb.latencyMillis = 20
        harness.tmdb.tooManyRequests(times = 2)
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))

        // When
        harness.lightSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).map { it.title } shouldBe listOf("Your Name.")
        harness.tmdb.maxInFlight shouldBe 1

    }

    test("an unrecognized short video under one minute keeps its exact millisecond duration on Light sync") {

        // Given
        val shortClip = harness.deviceFile("PXL_20251025_114315184.mp4")
        harness.deviceStorage.availableFiles = listOf(shortClip)
        harness.fileDurations[shortClip.name] = 54_550L

        // When
        harness.lightSync()

        // Then
        val media = harness.catalog.getMedias().single()
        media.artworkId shouldBe Artwork.UNKNOWN_ID
        media.duration shouldBe 54_550L

    }

    test("an existing unrecognized file with missing duration gets backfilled on the next Light sync without TMDB calls") {

        // Given: first sync failed to read duration so the file was saved with 0L
        val shortClip = harness.deviceFile("Holidays in Brittany.mkv")
        harness.deviceStorage.availableFiles = listOf(shortClip)
        harness.unreadableDurations += shortClip.name
        harness.lightSync()

        val saved = harness.catalog.getMedias().single().withProgress(time = 12_000L, status = Status.IS_WATCHING)
        harness.catalog.saveMedias(listOf(saved))
        saved.duration shouldBe 0L

        harness.unreadableDurations.clear()
        harness.fileDurations[shortClip.name] = 40_128L
        harness.tmdb.resetCalls()

        // When
        harness.lightSync()

        // Then
        val updated = harness.catalog.getMedias().single()
        updated.duration shouldBe 40_128L
        updated.currentTime shouldBe 12_000L
        updated.status shouldBe Status.IS_WATCHING
        harness.tmdb.callCount("search/{type}") shouldBe 0

    }

    test("an existing zero-duration media from an Unavailable source is skipped during Light sync duration backfill") {

        // Given
        val root = "content://nas/"
        val shortClip = harness.customFile(root, "Holidays in Brittany.mkv")
        val nasSource = harness.addCustomSource(root = root, files = listOf(shortClip))
        harness.unreadableDurations += shortClip.name
        harness.lightSync()

        nasSource.available = false
        harness.unreadableDurations.clear()
        harness.fileDurations[shortClip.name] = 40_128L

        // When
        harness.lightSync()

        // Then
        harness.catalog.getMedias().single().duration shouldBe 0L

    }

})

private fun Media.withProgress(time: Long, status: Status): Media = when (this) {
    is Movie -> copy(currentTime = time, status = status)
    is Episode -> copy(currentTime = time, status = status)
}
