package com.mskd.flux.ui.dimensions

import androidx.compose.ui.ExperimentalMediaQueryApi
import androidx.compose.ui.UiMediaScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalMediaQueryApi::class)
class ArtworkLayoutDimensionsTest : FunSpec({

    context("isBookPosture") {

        test("flat posture with no folds is not book posture") {
            val posture = UiMediaScope.WindowPosture(folds = emptyList())
            isBookPosture(posture) shouldBe false
        }

        test("flat vertical fold is not book posture") {
            val posture = UiMediaScope.WindowPosture(
                folds = listOf(
                    UiMediaScope.WindowFold(
                        state = UiMediaScope.FoldState.Flat,
                        orientation = UiMediaScope.FoldOrientation.Vertical,
                    )
                )
            )
            isBookPosture(posture) shouldBe false
        }

        test("tabletop posture (half-opened horizontal fold) is not book posture") {
            val posture = UiMediaScope.WindowPosture(
                folds = listOf(
                    UiMediaScope.WindowFold(
                        state = UiMediaScope.FoldState.HalfOpened,
                        orientation = UiMediaScope.FoldOrientation.Horizontal,
                    )
                )
            )
            isBookPosture(posture) shouldBe false
        }

        test("half-opened vertical fold is book posture") {
            val posture = UiMediaScope.WindowPosture(
                folds = listOf(
                    UiMediaScope.WindowFold(
                        state = UiMediaScope.FoldState.HalfOpened,
                        orientation = UiMediaScope.FoldOrientation.Vertical,
                    )
                )
            )
            isBookPosture(posture) shouldBe true
        }

        test("returns true when at least one fold is half-opened vertical") {
            val posture = UiMediaScope.WindowPosture(
                folds = listOf(
                    UiMediaScope.WindowFold(
                        state = UiMediaScope.FoldState.Flat,
                        orientation = UiMediaScope.FoldOrientation.Horizontal,
                    ),
                    UiMediaScope.WindowFold(
                        state = UiMediaScope.FoldState.HalfOpened,
                        orientation = UiMediaScope.FoldOrientation.Vertical,
                    ),
                )
            )
            isBookPosture(posture) shouldBe true
        }

    }

    context("shouldUseTwoPaneArtworkLayout") {

        test("1-column portrait FluxPreview devices") {
            // 1. Phone (411x923)
            shouldUseTwoPaneArtworkLayout(widthDp = 411.dp, heightDp = 923.dp) shouldBe false
            // 3. Foldable Closed (525x840)
            shouldUseTwoPaneArtworkLayout(widthDp = 525.dp, heightDp = 840.dp) shouldBe false
            // 6. Tablet 7" Portrait (600x1067)
            shouldUseTwoPaneArtworkLayout(widthDp = 600.dp, heightDp = 1067.dp) shouldBe false
        }

        test("2-column landscape and large-screen FluxPreview devices") {
            // 2. Phone Landscape (923x411)
            shouldUseTwoPaneArtworkLayout(widthDp = 923.dp, heightDp = 411.dp) shouldBe true
            // 5. Foldable 1:1 (840x840)
            shouldUseTwoPaneArtworkLayout(widthDp = 840.dp, heightDp = 840.dp) shouldBe true
            // 4. Foldable 4:3 (1120x840)
            shouldUseTwoPaneArtworkLayout(widthDp = 1120.dp, heightDp = 840.dp) shouldBe true
            // 7. Tablet 10" (1280x720)
            shouldUseTwoPaneArtworkLayout(widthDp = 1280.dp, heightDp = 720.dp) shouldBe true
        }

        test("medium landscape window uses 2-pane while compact landscape stays 1-column") {
            shouldUseTwoPaneArtworkLayout(widthDp = 600.dp, heightDp = 400.dp) shouldBe true
            shouldUseTwoPaneArtworkLayout(widthDp = 599.dp, heightDp = 400.dp) shouldBe false
            shouldUseTwoPaneArtworkLayout(widthDp = 600.dp, heightDp = 600.dp) shouldBe false
            shouldUseTwoPaneArtworkLayout(widthDp = 839.dp, heightDp = 839.dp) shouldBe false
        }

        test("book posture forces 2-pane even on narrow portrait bounds") {
            shouldUseTwoPaneArtworkLayout(widthDp = 411.dp, heightDp = 923.dp, isBookPosture = true) shouldBe true
            shouldUseTwoPaneArtworkLayout(widthDp = 525.dp, heightDp = 840.dp, isBookPosture = true) shouldBe true
        }

        test("tabletop posture follows standard window dimensions") {
            val tabletop = UiMediaScope.WindowPosture(
                folds = listOf(
                    UiMediaScope.WindowFold(
                        state = UiMediaScope.FoldState.HalfOpened,
                        orientation = UiMediaScope.FoldOrientation.Horizontal,
                    )
                )
            )
            shouldUseTwoPaneArtworkLayout(
                widthDp = 600.dp,
                heightDp = 1067.dp,
                isBookPosture = isBookPosture(tabletop),
            ) shouldBe false
            shouldUseTwoPaneArtworkLayout(
                widthDp = 840.dp,
                heightDp = 840.dp,
                isBookPosture = isBookPosture(tabletop),
            ) shouldBe true
        }

    }

    context("portraitArtworkHeaderHeight") {

        test("uses full 2:3 Poster height on Phone (411x923)") {
            portraitArtworkHeaderHeight(widthDp = 411.dp, heightDp = 923.dp).value shouldBe (616.5f plusOrMinus 0.01f)
        }

        test("caps at 70% of height on Foldable Closed (525x840) and Tablet 7\" Portrait (600x1067)") {
            portraitArtworkHeaderHeight(widthDp = 525.dp, heightDp = 840.dp).value shouldBe (588.0f plusOrMinus 0.01f)
            portraitArtworkHeaderHeight(widthDp = 600.dp, heightDp = 1067.dp).value shouldBe (746.9f plusOrMinus 0.01f)
        }

        test("caps at 70% of height on wide FluxPreview form factors") {
            portraitArtworkHeaderHeight(widthDp = 923.dp, heightDp = 411.dp).value shouldBe (287.7f plusOrMinus 0.01f)
            portraitArtworkHeaderHeight(widthDp = 840.dp, heightDp = 840.dp).value shouldBe (588.0f plusOrMinus 0.01f)
            portraitArtworkHeaderHeight(widthDp = 1120.dp, heightDp = 840.dp).value shouldBe (588.0f plusOrMinus 0.01f)
            portraitArtworkHeaderHeight(widthDp = 1280.dp, heightDp = 720.dp).value shouldBe (504.0f plusOrMinus 0.01f)
        }

    }

    context("twoPaneArtworkHeaderWidth") {

        test("computes 2:3 Poster width capped at 45% across all 7 FluxPreview form factors") {
            // 1. Phone (411x923) -> 45% cap
            twoPaneArtworkHeaderWidth(containerWidth = 411.dp, containerHeight = 923.dp).value shouldBe (184.95f plusOrMinus 0.01f)
            // 2. Phone Landscape (923x411) -> exact 2:3 height-driven width
            twoPaneArtworkHeaderWidth(containerWidth = 923.dp, containerHeight = 411.dp).value shouldBe (274.0f plusOrMinus 0.01f)
            // 3. Foldable Closed (525x840) -> 45% cap
            twoPaneArtworkHeaderWidth(containerWidth = 525.dp, containerHeight = 840.dp).value shouldBe (236.25f plusOrMinus 0.01f)
            // 4. Foldable 4:3 (1120x840) -> 45% cap
            twoPaneArtworkHeaderWidth(containerWidth = 1120.dp, containerHeight = 840.dp).value shouldBe (504.0f plusOrMinus 0.01f)
            // 5. Foldable 1:1 (840x840) -> 45% cap
            twoPaneArtworkHeaderWidth(containerWidth = 840.dp, containerHeight = 840.dp).value shouldBe (378.0f plusOrMinus 0.01f)
            // 6. Tablet 7" (600x1067) -> 45% cap
            twoPaneArtworkHeaderWidth(containerWidth = 600.dp, containerHeight = 1067.dp).value shouldBe (270.0f plusOrMinus 0.01f)
            // 7. Tablet 10" (1280x720) -> exact 2:3 height-driven width
            twoPaneArtworkHeaderWidth(containerWidth = 1280.dp, containerHeight = 720.dp).value shouldBe (480.0f plusOrMinus 0.01f)
        }

    }

    context("seasonsColumnsForWidth") {

        test("keeps default columns on phone portrait and narrow 2-pane right pane (Foldable 1:1)") {
            seasonsColumnsForWidth(containerWidthDp = 379.dp, defaultColumns = 3) shouldBe 3
            seasonsColumnsForWidth(containerWidthDp = 460.dp, defaultColumns = 3) shouldBe 3
        }

        test("scales smoothly to 4 and 5 columns on wider panes and caps at 5") {
            seasonsColumnsForWidth(containerWidthDp = 584.dp, defaultColumns = 3) shouldBe 4
            seasonsColumnsForWidth(containerWidthDp = 649.dp, defaultColumns = 3) shouldBe 4
            seasonsColumnsForWidth(containerWidthDp = 768.dp, defaultColumns = 3) shouldBe 5
            seasonsColumnsForWidth(containerWidthDp = 1200.dp, defaultColumns = 3) shouldBe 5
        }

        test("respects user defaultColumns bounds and handles invalid widths safely") {
            seasonsColumnsForWidth(containerWidthDp = 300.dp, defaultColumns = 2) shouldBe 2
            seasonsColumnsForWidth(containerWidthDp = 460.dp, defaultColumns = 2) shouldBe 3
            seasonsColumnsForWidth(containerWidthDp = 400.dp, defaultColumns = 6) shouldBe 6
            seasonsColumnsForWidth(containerWidthDp = 0.dp, defaultColumns = 3) shouldBe 3
            seasonsColumnsForWidth(containerWidthDp = (-10).dp, defaultColumns = 3) shouldBe 3
            seasonsColumnsForWidth(containerWidthDp = Dp.Unspecified, defaultColumns = 3) shouldBe 3
            seasonsColumnsForWidth(containerWidthDp = 0.dp, defaultColumns = 0) shouldBe 1
        }

    }

})
