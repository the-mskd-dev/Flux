package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.language.Language
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/**
 * Logo of the Artwork recorded by the Sync, observed through the Catalog in database and the TMDB calls.
 * See .scratch/artwork-logos/specs.md.
 */
class SyncLogoBehaviourTest : FunSpec({

    lateinit var harness: SyncHarness

    beforeTest { harness = SyncHarness() }
    afterTest { harness.close() }

    suspend fun logoOf(title: String): String? =
        harness.catalog.getArtworks(includePrivates = true).single { it.title == title }.logoPath

    test("a new Artwork gets its Logo from the details call, with no images call") {

        // Given
        harness.settings.setDataLanguage(Language.ENGLISH)
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))

        // When
        harness.lightSync()

        // Then
        logoOf("Your Name.") shouldBe "/your-name-en.png"
        harness.tmdb.callCount("movie/{id}/images") shouldBe 0
        harness.tmdb.callCount("tv/{id}/images") shouldBe 0

    }

    test("the Logo in the data language is preferred, the best rated PNG of that language") {

        // Given
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))

        // When
        harness.lightSync()

        // Then
        logoOf("Your Name.") shouldBe "/your-name-fr-best.png"

    }

    test("without a Logo in the data language nor in English, the language-less Logo is chosen") {

        // Given
        harness.settings.setDataLanguage(Language.FRENCH)
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E01.mkv"))

        // When
        harness.lightSync()

        // Then
        logoOf("Naruto Shippūden") shouldBe "/naruto-textless.png"

    }

    test("an Artwork with only SVG Logo, or none, is saved with no Logo") {

        // Given
        harness.settings.setDataLanguage(Language.ENGLISH)
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Forgotten Tale (2015).mkv"),
            harness.deviceFile("Lost Pages S01E01.mkv"),
        )

        // When
        harness.lightSync()

        // Then
        logoOf("Forgotten Tale") shouldBe ""
        logoOf("Lost Pages") shouldBe ""

    }

    test("a Full sync refreshes the Logo") {

        // Given
        harness.settings.setDataLanguage(Language.ENGLISH)
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        harness.settings.setDataLanguage(Language.FRENCH)

        // When
        harness.fullSync()

        // Then
        logoOf("Your Name.") shouldBe "/your-name-fr-best.png"

    }

    test("the Unknown Artwork is never searched for a Logo") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Holidays in Brittany.mkv"))

        // When
        harness.lightSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).single { it.isUnknown }.logoPath shouldBe null
        harness.tmdb.callCount("movie/{id}/images") shouldBe 0
        harness.tmdb.callCount("tv/{id}/images") shouldBe 0

    }

    test("a Light sync preserves showLogo = false on existing Artworks and when adding a new Episode to a Show") {

        // Given
        harness.settings.setDataLanguage(Language.ENGLISH)
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.lightSync()
        val yourName = harness.catalog.getArtworks(includePrivates = true).single { it.title == "Your Name." }
        val show = harness.catalog.getArtworks(includePrivates = true).single { it.title == "Naruto Shippūden" }
        yourName.showLogo shouldBe true
        show.showLogo shouldBe true
        harness.catalog.setArtworkShowLogo(artworkId = yourName.id, showLogo = false)
        harness.catalog.setArtworkShowLogo(artworkId = show.id, showLogo = false)

        // When
        harness.deviceStorage.availableFiles += harness.deviceFile("Naruto Shippuden S01E02.mkv")
        harness.lightSync()

        // Then
        harness.catalog.getEpisodes(artworkId = show.id).size shouldBe 2
        harness.catalog.getArtwork(artworkId = yourName.id)!!.showLogo shouldBe false
        harness.catalog.getArtwork(artworkId = show.id)!!.showLogo shouldBe false

    }

    test("a Full sync resets showLogo to true for every Artwork") {

        // Given
        harness.settings.setDataLanguage(Language.ENGLISH)
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.lightSync()
        val yourName = harness.catalog.getArtworks(includePrivates = true).single { it.title == "Your Name." }
        val show = harness.catalog.getArtworks(includePrivates = true).single { it.title == "Naruto Shippūden" }
        harness.catalog.setArtworkShowLogo(artworkId = yourName.id, showLogo = false)
        harness.catalog.setArtworkShowLogo(artworkId = show.id, showLogo = false)

        // When
        harness.fullSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).forEach { artwork ->
            artwork.showLogo shouldBe true
        }

    }

})
