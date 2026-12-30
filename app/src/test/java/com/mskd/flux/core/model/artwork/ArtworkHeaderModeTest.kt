package com.mskd.flux.core.model.artwork

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class ArtworkHeaderModeTest : FunSpec({

    context("blurred header enabled") {

        test("a Movie page shows the blurred header") {
            ArtworkHeaderMode.of(pageType = ArtworkPageType.MOVIE, blurredHeader = true) shouldBe ArtworkHeaderMode.BLURRED
        }

        test("a Show page shows the blurred header") {
            ArtworkHeaderMode.of(pageType = ArtworkPageType.SHOW, blurredHeader = true) shouldBe ArtworkHeaderMode.BLURRED
        }

        test("a Season page shows the blurred header") {
            ArtworkHeaderMode.of(pageType = ArtworkPageType.SEASON, blurredHeader = true) shouldBe ArtworkHeaderMode.BLURRED
        }

    }

    context("blurred header disabled") {

        test("a Movie page shows the normal header") {
            ArtworkHeaderMode.of(pageType = ArtworkPageType.MOVIE, blurredHeader = false) shouldBe ArtworkHeaderMode.NORMAL
        }

        test("a Show page shows the normal header") {
            ArtworkHeaderMode.of(pageType = ArtworkPageType.SHOW, blurredHeader = false) shouldBe ArtworkHeaderMode.NORMAL
        }

        test("a Season page shows the normal header") {
            ArtworkHeaderMode.of(pageType = ArtworkPageType.SEASON, blurredHeader = false) shouldBe ArtworkHeaderMode.NORMAL
        }

    }

    context("artworkImagePath") {

        val tmdbOnly = Artwork(
            imagePath = "/tmdb_poster.jpg",
            bannerPath = "/tmdb_backdrop.jpg",
        )
        val withCustomImages = tmdbOnly.copy(
            customPosterPath = "/custom_poster.jpg",
            customBackdropPath = "/custom_backdrop.jpg",
        )

        test("returns the TMDB poster in both modes when no custom poster is set") {
            tmdbOnly.artworkImagePath(ArtworkHeaderMode.NORMAL) shouldBe "/tmdb_poster.jpg"
            tmdbOnly.artworkImagePath(ArtworkHeaderMode.BLURRED) shouldBe "/tmdb_poster.jpg"
        }

        test("returns the custom poster in both modes when set") {
            withCustomImages.artworkImagePath(ArtworkHeaderMode.NORMAL) shouldBe "/custom_poster.jpg"
            withCustomImages.artworkImagePath(ArtworkHeaderMode.BLURRED) shouldBe "/custom_poster.jpg"
        }

    }

    context("headerPosterPath") {

        val artwork = Artwork(
            imagePath = "/show_poster.jpg",
            bannerPath = "/show_backdrop.jpg",
        )
        val artworkWithCustomPoster = artwork.copy(customPosterPath = "/custom_show_poster.jpg")

        test("returns the season poster when non-blank") {
            artwork.headerPosterPath(seasonPosterPath = "/season_poster.jpg") shouldBe "/season_poster.jpg"
            artworkWithCustomPoster.headerPosterPath(seasonPosterPath = "/season_poster.jpg") shouldBe "/season_poster.jpg"
        }

        test("falls back to shownPosterPath when seasonPosterPath is null") {
            artwork.headerPosterPath(seasonPosterPath = null) shouldBe "/show_poster.jpg"
            artworkWithCustomPoster.headerPosterPath(seasonPosterPath = null) shouldBe "/custom_show_poster.jpg"
        }

        test("falls back to shownPosterPath when seasonPosterPath is blank") {
            artwork.headerPosterPath(seasonPosterPath = "   ") shouldBe "/show_poster.jpg"
            artworkWithCustomPoster.headerPosterPath(seasonPosterPath = "") shouldBe "/custom_show_poster.jpg"
        }

    }

})
