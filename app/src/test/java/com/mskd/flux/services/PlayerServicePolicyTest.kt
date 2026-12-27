package com.mskd.flux.services

import com.mskd.flux.configs.fluxExtensions
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PlayerServicePolicyTest : FunSpec({

    fluxExtensions()

    val ownPackage = "com.mskd.flux"
    val externalPackage = "com.android.systemui"

    context("decideSessionAccess") {
        test("rejects ACTION_MEDIA_BUTTON fallback even when media is active") {
            PlayerServicePolicy.decideSessionAccess(
                controllerPackageName = ownPackage,
                ownPackageName = ownPackage,
                controllerTypeHint = PlayerServicePolicy.ACTION_MEDIA_BUTTON,
                hasActiveMedia = true,
            ) shouldBe SessionAccessDecision.REJECT
        }

        test("rejects TYPE_CRASH_RECOVERY fallback") {
            PlayerServicePolicy.decideSessionAccess(
                controllerPackageName = "android.media.session.MediaController",
                ownPackageName = ownPackage,
                controllerTypeHint = PlayerServicePolicy.CONTROLLER_TYPE_CRASH_RECOVERY,
                hasActiveMedia = false,
            ) shouldBe SessionAccessDecision.REJECT
        }

        test("rejects legacy MediaBrowserService clients") {
            PlayerServicePolicy.decideSessionAccess(
                controllerPackageName = PlayerServicePolicy.LEGACY_MEDIA_BROWSER_PACKAGE,
                ownPackageName = ownPackage,
                controllerTypeHint = null,
                hasActiveMedia = true,
            ) shouldBe SessionAccessDecision.REJECT
        }

        test("creates or returns session for Flux own package") {
            PlayerServicePolicy.decideSessionAccess(
                controllerPackageName = ownPackage,
                ownPackageName = ownPackage,
                controllerTypeHint = null,
                hasActiveMedia = false,
            ) shouldBe SessionAccessDecision.CREATE_OR_RETURN
        }

        test("returns existing session for external controller when media is active") {
            PlayerServicePolicy.decideSessionAccess(
                controllerPackageName = externalPackage,
                ownPackageName = ownPackage,
                controllerTypeHint = null,
                hasActiveMedia = true,
            ) shouldBe SessionAccessDecision.RETURN_EXISTING_ONLY
        }

        test("rejects external controller when no media is active") {
            PlayerServicePolicy.decideSessionAccess(
                controllerPackageName = externalPackage,
                ownPackageName = ownPackage,
                controllerTypeHint = null,
                hasActiveMedia = false,
            ) shouldBe SessionAccessDecision.REJECT
        }
    }

    context("decideStartCommandGuard") {
        test("returns NONE for null START_STICKY restart intent") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = true,
                action = null,
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = true,
                isPlaybackOngoing = false,
                hasActiveMedia = false,
                hasInternalAppController = false,
            ) shouldBe StartCommandGuardDecision.NONE
        }

        test("returns NONE for Media3 self-intent with UID") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = null,
                hasMedia3SelfIntentUid = true,
                isFirstStartWithoutSession = false,
                isPlaybackOngoing = false,
                hasActiveMedia = false,
                hasInternalAppController = false,
            ) shouldBe StartCommandGuardDecision.NONE
        }

        test("returns NONE when playback is already ongoing in foreground") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = PlayerServicePolicy.ACTION_MEDIA_BUTTON,
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = false,
                isPlaybackOngoing = true,
                hasActiveMedia = false,
                hasInternalAppController = false,
            ) shouldBe StartCommandGuardDecision.NONE
        }

        test("returns NONE when active media is loaded") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = PlayerServicePolicy.ACTION_MEDIA_BUTTON,
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = false,
                isPlaybackOngoing = false,
                hasActiveMedia = true,
                hasInternalAppController = true,
            ) shouldBe StartCommandGuardDecision.NONE
        }

        test("returns NONE on first cold start without session for ACTION_MEDIA_BUTTON (handled by Media3 stopSelfSafely)") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = PlayerServicePolicy.ACTION_MEDIA_BUTTON,
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = true,
                isPlaybackOngoing = false,
                hasActiveMedia = false,
                hasInternalAppController = false,
            ) shouldBe StartCommandGuardDecision.NONE
        }

        test("returns NONE on first cold start without session for ACTION_MEDIA3_CUSTOM_NOTIFICATION") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = PlayerServicePolicy.ACTION_MEDIA3_CUSTOM_NOTIFICATION,
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = true,
                isPlaybackOngoing = false,
                hasActiveMedia = false,
                hasInternalAppController = false,
            ) shouldBe StartCommandGuardDecision.NONE
        }

        test("satisfies FGS and stops on warm ACTION_MEDIA_BUTTON without active media or internal controller") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = PlayerServicePolicy.ACTION_MEDIA_BUTTON,
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = false,
                isPlaybackOngoing = false,
                hasActiveMedia = false,
                hasInternalAppController = false,
            ) shouldBe StartCommandGuardDecision.SATISFY_FGS_AND_STOP
        }

        test("satisfies FGS and keeps bound on warm ACTION_MEDIA_BUTTON when internal controller is connected without media yet") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = PlayerServicePolicy.ACTION_MEDIA_BUTTON,
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = false,
                isPlaybackOngoing = false,
                hasActiveMedia = false,
                hasInternalAppController = true,
            ) shouldBe StartCommandGuardDecision.SATISFY_FGS_AND_KEEP_BOUND
        }

        test("satisfies FGS and stops for unexpected non-null intent without self-intent UID when not foreground and no active media") {
            PlayerServicePolicy.decideStartCommandGuard(
                isNullIntent = false,
                action = "com.mskd.flux.UNEXPECTED_START",
                hasMedia3SelfIntentUid = false,
                isFirstStartWithoutSession = true,
                isPlaybackOngoing = false,
                hasActiveMedia = false,
                hasInternalAppController = false,
            ) shouldBe StartCommandGuardDecision.SATISFY_FGS_AND_STOP
        }
    }

    context("shouldStopAfterDisconnect") {
        test("stops when last internal app controller disconnects") {
            PlayerServicePolicy.shouldStopAfterDisconnect(
                disconnectedIsInternalApp = true,
                remainingInternalAppControllers = 0,
            ) shouldBe true
        }

        test("does not stop when another internal app controller remains connected") {
            PlayerServicePolicy.shouldStopAfterDisconnect(
                disconnectedIsInternalApp = true,
                remainingInternalAppControllers = 1,
            ) shouldBe false
        }

        test("does not stop when an external controller disconnects") {
            PlayerServicePolicy.shouldStopAfterDisconnect(
                disconnectedIsInternalApp = false,
                remainingInternalAppControllers = 0,
            ) shouldBe false
        }
    }

    context("shouldStopOnForegroundStartNotAllowed") {
        test("stops when not ongoing in foreground and no internal controller is bound") {
            PlayerServicePolicy.shouldStopOnForegroundStartNotAllowed(
                isPlaybackOngoing = false,
                hasInternalAppController = false,
            ) shouldBe true
        }

        test("does not stop when playback is ongoing or internal controller is bound") {
            PlayerServicePolicy.shouldStopOnForegroundStartNotAllowed(
                isPlaybackOngoing = true,
                hasInternalAppController = false,
            ) shouldBe false
            PlayerServicePolicy.shouldStopOnForegroundStartNotAllowed(
                isPlaybackOngoing = false,
                hasInternalAppController = true,
            ) shouldBe false
        }
    }
})
