package com.mskd.flux.features.catalog.sync

import com.mskd.flux.core.model.artwork.Artwork
import com.mskd.flux.core.model.artwork.ContentType
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/**
 * Custom image of an Artwork, observed through the Catalog in database.
 * See .scratch/poster-selection/specs.md.
 */
class CustomImageBehaviourTest : FunSpec({

    lateinit var harness: SyncHarness

    val yourNameId = 372058L
    val forgottenTale = Artwork(id = 990002, title = "Forgotten Tale", type = ContentType.MOVIE)

    beforeTest { harness = SyncHarness() }
    afterTest { harness.close() }

    suspend fun artworkOf(title: String) =
        harness.catalog.getArtworks(includePrivates = true).single { it.title == title }

    test("a custom Backdrop set on an Artwork is read back from the Catalog, the rest of the Artwork untouched") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        val before = artworkOf("Your Name.")

        // When
        harness.catalog.setArtworkCustomBackdrop(artworkId = before.id, path = "/chosen-backdrop.jpg")

        // Then
        val after = artworkOf("Your Name.")
        after.customBackdropPath shouldBe "/chosen-backdrop.jpg"
        after.customPosterPath shouldBe null
        after.copy(customBackdropPath = null) shouldBe before

    }

    test("a Light sync keeps the custom Backdrop and custom Poster of every Artwork") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        val yourName = artworkOf("Your Name.")
        harness.catalog.setArtworkCustomBackdrop(artworkId = yourName.id, path = "/chosen-backdrop.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = yourName.id, path = "/chosen-poster.jpg")
        harness.catalog.setArtworkCustomLogo(artworkId = yourName.id, path = "/chosen-logo.png")

        // When
        harness.deviceStorage.availableFiles += harness.deviceFile("Naruto Shippuden S01E01.mkv")
        harness.lightSync()

        // Then
        val after = artworkOf("Your Name.")
        after.customBackdropPath shouldBe "/chosen-backdrop.jpg"
        after.customPosterPath shouldBe "/chosen-poster.jpg"
        after.customLogoPath shouldBe "/chosen-logo.png"
        after.logoPath shouldBe yourName.logoPath

    }

    test("a Light sync that adds a new Episode to a Show keeps its Custom image") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Naruto Shippuden S01E01.mkv"))
        harness.lightSync()
        val show = artworkOf("Naruto Shippūden")
        harness.catalog.setArtworkCustomBackdrop(artworkId = show.id, path = "/chosen-backdrop.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = show.id, path = "/chosen-poster.jpg")

        // When
        harness.deviceStorage.availableFiles += harness.deviceFile("Naruto Shippuden S01E02.mkv")
        harness.lightSync()

        // Then
        harness.catalog.getEpisodes(artworkId = show.id).size shouldBe 2
        val after = artworkOf("Naruto Shippūden")
        after.customBackdropPath shouldBe "/chosen-backdrop.jpg"
        after.customPosterPath shouldBe "/chosen-poster.jpg"

    }

    test("a Full sync clears the Custom image of every Artwork") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Naruto Shippuden S01E01.mkv"),
        )
        harness.lightSync()
        val yourName = artworkOf("Your Name.")
        val show = artworkOf("Naruto Shippūden")
        harness.catalog.setArtworkCustomBackdrop(artworkId = yourName.id, path = "/8x9iKH8kWA0zdkgNdpAew7OstYe.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = yourName.id, path = "/vfJFJPepRKapMd5G2ro7klIRysq.jpg")
        harness.catalog.setArtworkCustomBackdrop(artworkId = show.id, path = "/show-backdrop.jpg")
        harness.catalog.setArtworkCustomLogo(artworkId = show.id, path = "/show-logo.png")

        // When
        harness.fullSync()

        // Then
        harness.catalog.getArtworks(includePrivates = true).forEach { artwork ->
            artwork.customBackdropPath shouldBe null
            artwork.customPosterPath shouldBe null
            artwork.customLogoPath shouldBe null
        }
        artworkOf("Your Name.").imagePath shouldBe yourName.imagePath

    }

    test("a Manual identification to a new Artwork gives it no Custom image") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        harness.catalog.setArtworkCustomBackdrop(artworkId = yourNameId, path = "/8x9iKH8kWA0zdkgNdpAew7OstYe.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = yourNameId, path = "/vfJFJPepRKapMd5G2ro7klIRysq.jpg")
        harness.catalog.setArtworkCustomLogo(artworkId = yourNameId, path = "/your-name-logo.png")

        // When
        harness.identifyManually(artworkId = yourNameId, target = forgottenTale)

        // Then
        val artwork = harness.catalog.getArtwork(artworkId = forgottenTale.id)!!
        artwork.customBackdropPath shouldBe null
        artwork.customPosterPath shouldBe null
        artwork.customLogoPath shouldBe null

    }

    test("a Manual identification into an Artwork of the Catalog keeps its Custom image") {

        // Given
        harness.deviceStorage.availableFiles = listOf(
            harness.deviceFile("Your Name (2016).mkv"),
            harness.deviceFile("Forgotten Tale (2015).mkv"),
        )
        harness.lightSync()
        harness.catalog.setArtworkCustomBackdrop(artworkId = forgottenTale.id, path = "/tale-backdrop.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = forgottenTale.id, path = "/tale-poster.jpg")

        // When
        harness.identifyManually(artworkId = yourNameId, target = forgottenTale)

        // Then
        val artwork = harness.catalog.getArtwork(artworkId = forgottenTale.id)!!
        artwork.customBackdropPath shouldBe "/tale-backdrop.jpg"
        artwork.customPosterPath shouldBe "/tale-poster.jpg"

    }

    test("the custom Backdrop and custom Poster are part of the images to prefetch, so they are available offline") {

        // Given
        harness.deviceStorage.availableFiles = listOf(harness.deviceFile("Your Name (2016).mkv"))
        harness.lightSync()
        harness.catalog.setArtworkCustomBackdrop(artworkId = yourNameId, path = "/chosen-backdrop.jpg")
        harness.catalog.setArtworkCustomPoster(artworkId = yourNameId, path = "/chosen-poster.jpg")
        harness.catalog.setArtworkCustomLogo(artworkId = yourNameId, path = "/chosen-logo.png")

        // When
        val paths = harness.catalog.getAllImagesPaths()
        val images = paths.images

        // Then
        images.count { it == "/chosen-backdrop.jpg" } shouldBe 1
        images.count { it == "/chosen-poster.jpg" } shouldBe 1
        paths.logos.count { it == "/chosen-logo.png" } shouldBe 1

    }

})
