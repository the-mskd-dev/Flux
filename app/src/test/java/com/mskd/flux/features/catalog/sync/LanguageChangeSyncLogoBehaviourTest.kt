package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.language.Language
import com.mskd.flux.features.catalog.domain.model.SyncState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Behaviour of the Logos Sync step in refresh-all mode during a Language change,
 * observed through the Catalog in database, the Sync state, the images prefetch, and the TMDB calls.
 */
class LanguageChangeSyncLogoBehaviourTest : FunSpec({

    lateinit var harness: SyncHarness

    beforeTest {
        harness = SyncHarness()
        harness.settings.setDataLanguage(Language.ENGLISH)
    }
    afterTest { harness.close() }

    suspend fun logoOf(artworkId: Long): String? =
        harness.catalog.getArtwork(artworkId = artworkId)?.logoPath

    fun imagesCallCount() =
        harness.tmdb.callCount("movie/{id}/images") + harness.tmdb.callCount("tv/{id}/images")

    suspend fun englishCatalog(vararg files: String) {
        harness.deviceStorage.availableFiles = files.map { harness.deviceFile(it) }
        harness.lightSync()
        harness.tmdb.resetCalls()
    }

    test("during a Language change, every Artwork has its Logo searched again in the new data language without details calls") {

        // Given
        englishCatalog("Your Name (2016).mkv", "Naruto Shippuden S01E01.mkv")
        logoOf(372058L) shouldBe "/your-name-en.png"
        logoOf(31910L) shouldBe "/naruto-textless.png"

        // When: switching to French
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then: Inception gets its French Logo
        logoOf(372058L) shouldBe "/your-name-fr-best.png"
        logoOf(31910L) shouldBe "/naruto-textless.png"
        harness.tmdb.callCount("movie/{id}") shouldBe 0
        harness.tmdb.callCount("tv/{id}") shouldBe 0
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)

        // When: switching to German
        harness.settings.setDataLanguage(Language.GERMAN)
        harness.languageChangeSync()

        // Then: Naruto Shippūden gets its German Logo
        logoOf(31910L) shouldBe "/naruto-de.png"
        harness.tmdb.callCount("movie/{id}") shouldBe 0
        harness.tmdb.callCount("tv/{id}") shouldBe 0
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)

    }

    test("during a Light sync, only Artwork never searched before are searched for a Logo") {

        // Given
        englishCatalog("Your Name (2016).mkv", "Naruto Shippuden S01E01.mkv")
        harness.catalog.setArtworkLogo(artworkId = 31910L, logoPath = null)
        harness.settings.setDataLanguage(Language.GERMAN)

        // When
        harness.lightSync()

        // Then: Inception keeps its English Logo without an images lookup; Naruto Shippūden is backfilled in German
        logoOf(372058L) shouldBe "/your-name-en.png"
        logoOf(31910L) shouldBe "/naruto-de.png"
        harness.tmdb.callCount("movie/{id}/images") shouldBe 0
        harness.tmdb.callCount("tv/{id}/images") shouldBe 1

    }

    test("a Private Artwork gets its new Logo during a Language change") {

        // Given
        englishCatalog("Your Name (2016).mkv")
        harness.catalog.setArtworkPrivate(artworkId = 372058L, isPrivate = true)

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        val yourName = harness.catalog.getArtwork(artworkId = 372058L)!!
        yourName.logoPath shouldBe "/your-name-fr-best.png"
        yourName.isPrivate shouldBe true

    }

    test("the Unknown Artwork is never searched for a Logo during a Language change") {

        // Given
        englishCatalog("Holidays in Brittany.mkv")

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).single { it.isUnknown }.logoPath shouldBe null
        imagesCallCount() shouldBe 0

    }

    test("an Artwork with no Logo gets one in the new language, and loses it back in the former language") {

        // Given
        englishCatalog("Forgotten Tale (2015).mkv")
        logoOf(990002L) shouldBe ""

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        logoOf(990002L) shouldBe "/forgotten-tale-fr.png"

        // When
        harness.settings.setDataLanguage(Language.ENGLISH)
        harness.languageChangeSync()

        // Then
        logoOf(990002L) shouldBe ""

    }

    test("a failed Logo lookup keeps the previous Logo, does not stop other Artwork, and records no Failed file") {

        // Given
        englishCatalog("Your Name (2016).mkv", "Forgotten Tale (2015).mkv")
        harness.tmdb.failEndpoint("movie/372058/images")

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        logoOf(372058L) shouldBe "/your-name-en.png"
        logoOf(990002L) shouldBe "/forgotten-tale-fr.png"
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)

    }

    test("a network failure keeps the previous Logos without recording any Failed file") {

        // Given
        englishCatalog("Your Name (2016).mkv", "Naruto Shippuden S01E01.mkv")
        harness.tmdb.cutNetwork()

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        logoOf(372058L) shouldBe "/your-name-en.png"
        logoOf(31910L) shouldBe "/naruto-textless.png"
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)

    }

    test("without a TMDB token, no Logo lookups are fired and previous Logos are preserved cleanly") {

        // Given
        englishCatalog("Your Name (2016).mkv")
        harness.token.saveToken("")

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        logoOf(372058L) shouldBe "/your-name-en.png"
        imagesCallCount() shouldBe 0
        harness.tmdb.totalCallCount shouldBe 0
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)

    }

    test("Custom images (Backdrop, Poster, and Logo) are preserved during a Language change and a custom Logo skips the Logo lookup") {

        // Given
        englishCatalog("Your Name (2016).mkv", "Forgotten Tale (2015).mkv")
        harness.catalog.setArtworkCustomBackdrop(artworkId = 372058L, path = "/custom-backdrop.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = 372058L, path = "/custom-poster.jpg")
        harness.catalog.setArtworkCustomLogo(artworkId = 372058L, path = "/custom-logo.png")
        harness.catalog.setArtworkCustomBackdrop(artworkId = 990002L, path = "/tale-backdrop.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = 990002L, path = "/tale-poster.jpg")

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        val yourName = harness.catalog.getArtwork(artworkId = 372058L)!!
        harness.tmdb.callCount("movie/372058/images") shouldBe 0
        yourName.logoPath shouldBe "/your-name-en.png"
        yourName.customBackdropPath shouldBe "/custom-backdrop.jpg"
        yourName.customPosterPath shouldBe "/custom-poster.jpg"
        yourName.customLogoPath shouldBe "/custom-logo.png"

        val forgottenTale = harness.catalog.getArtwork(artworkId = 990002L)!!
        forgottenTale.logoPath shouldBe "/forgotten-tale-fr.png"
        forgottenTale.customBackdropPath shouldBe "/tale-backdrop.jpg"
        forgottenTale.customPosterPath shouldBe "/tale-poster.jpg"

    }

    test("a Language change preserves showLogo = false") {

        // Given
        englishCatalog("Your Name (2016).mkv", "Naruto Shippuden S01E01.mkv")
        harness.catalog.setArtworkShowLogo(artworkId = 372058L, showLogo = false)

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.languageChangeSync()

        // Then
        val yourName = harness.catalog.getArtwork(artworkId = 372058L)!!
        yourName.showLogo shouldBe false
        yourName.logoPath shouldBe "/your-name-fr-best.png"
        harness.catalog.getArtwork(artworkId = 31910L)!!.showLogo shouldBe true

    }

    test("the new Logo is not overwritten by the translated Artwork saved during a Language change") {

        // Given
        englishCatalog("Naruto Shippuden S01E01.mkv")
        // The translation is slow to come: a Logo saved meanwhile would be overwritten by the translated Artwork
        harness.tmdb.pause("tv/{id}/translations")

        // When
        harness.settings.setDataLanguage(Language.GERMAN)
        harness.requestLanguageChangeSync()
        withTimeout(10.seconds) {
            while (harness.tmdb.callCount("tv/{id}/translations") == 0) delay(10)
        }
        // Leaves time to a Logo searched before the end of the translations to be saved; none is expected
        withTimeoutOrNull(500.milliseconds) {
            while (harness.tmdb.callCount("tv/{id}/images") == 0) delay(10)
        }

        // Then
        harness.tmdb.callCount("tv/{id}/images") shouldBe 0

        // When
        harness.tmdb.resume()
        harness.awaitIdle()

        // Then
        val narutoShippuden = harness.catalog.getArtwork(artworkId = 31910L)!!
        narutoShippuden.description shouldBe "Naruto Shippuuden knüpft direkt an die Rückkehr Narutos und seines Lehrers Jiraiyas von ihrer Trainingsreise an. Zweieinhalb Jahre sind seitdem vergangen. In Shippuuden erlangt die geheime Ninja-Organisation Akatsuki mehr und mehr an Bedeutung, denn diese ist hinter Naruto bzw. dem in ihm wohnenden Dämon her. Zusammen mit seiner Freundin Sakura und dem Meister Kakashi ruft Naruto das Team Kakashi ins Leben. Und so nimmt der Kampf zwischen den beiden rivalisierenden Teams seinen Lauf."
        narutoShippuden.logoPath shouldBe "/naruto-de.png"

    }

    test("the images are prefetched once the Logos are updated, so they are available offline") {

        // Given
        englishCatalog("Your Name (2016).mkv")
        val prefetchesBefore = harness.prefetch.prefetchCount
        harness.tmdb.pause("movie/{id}/images")

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.requestLanguageChangeSync()
        withTimeout(10.seconds) {
            while (harness.tmdb.callCount("movie/{id}/images") == 0) delay(10)
        }

        // Then
        harness.prefetch.prefetchCount shouldBe prefetchesBefore

        // When
        harness.tmdb.resume()
        harness.awaitIdle()

        // Then
        logoOf(372058L) shouldBe "/your-name-fr-best.png"
        harness.prefetch.prefetchCount shouldBe prefetchesBefore + 1

    }

    test("Sync progress declares and completes units for Logo lookups during a Language change") {

        // Given
        englishCatalog("Your Name (2016).mkv", "Naruto Shippuden S01E01.mkv", "Forgotten Tale (2015).mkv")
        val statesBefore = harness.states.size
        harness.tmdb.pause("tv/{id}/images")

        // When
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.requestLanguageChangeSync()
        withTimeout(10.seconds) {
            while (
                logoOf(372058L) != "/your-name-fr-best.png" ||
                logoOf(990002L) != "/forgotten-tale-fr.png" ||
                harness.tmdb.callCount("tv/{id}/images") == 0
            ) {
                delay(10)
            }
        }
        val duringLogos = harness.states.last().shouldBeInstanceOf<SyncState.Syncing>().progress

        harness.tmdb.resume()
        harness.awaitIdle()

        // Then
        logoOf(31910L) shouldBe "/naruto-textless.png"
        val progresses = harness.states.drop(statesBefore).filterIsInstance<SyncState.Syncing>().map { it.progress }
        progresses.zipWithNext().all { (previous, next) -> next >= previous } shouldBe true
        progresses.distinct().size shouldBeGreaterThan 1
        (duringLogos > 0f && duringLogos < 0.85f) shouldBe true
        (progresses.dropLast(1).max() > duringLogos) shouldBe true
        progresses.dropLast(1).all { it < 1f } shouldBe true
        progresses.last() shouldBe 1f
        harness.states.last() shouldBe SyncState.Idle(failedFiles = 0)

    }

})
