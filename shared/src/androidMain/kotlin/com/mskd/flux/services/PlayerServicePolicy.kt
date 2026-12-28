package com.mskd.flux.services

enum class SessionAccessDecision {
    CREATE_OR_RETURN,
    RETURN_EXISTING_ONLY,
    REJECT,
}

enum class StartCommandGuardDecision {
    NONE,
    SATISFY_FGS_AND_KEEP_BOUND,
    SATISFY_FGS_AND_STOP,
}

/**
 * Pure lifecycle decision policy for [PlayerService] foreground-service and session access rules.
 */
object PlayerServicePolicy {
    const val ACTION_MEDIA_BUTTON = "android.intent.action.MEDIA_BUTTON"
    const val ACTION_MEDIA3_CUSTOM_NOTIFICATION = "androidx.media3.session.CUSTOM_NOTIFICATION_ACTION"
    const val EXTRA_MEDIA3_SELF_INTENT_UID = "androidx.media3.session.intent.uid"
    const val CONTROLLER_TYPE_CRASH_RECOVERY = "androidx.media3.session.sticky.crash"
    const val LEGACY_MEDIA_BROWSER_PACKAGE = "android.media.browse.MediaBrowserService"

    fun decideSessionAccess(
        controllerPackageName: String,
        ownPackageName: String,
        controllerTypeHint: String?,
        hasActiveMedia: Boolean,
    ): SessionAccessDecision {
        if (controllerTypeHint == ACTION_MEDIA_BUTTON ||
            controllerTypeHint == CONTROLLER_TYPE_CRASH_RECOVERY ||
            controllerPackageName == LEGACY_MEDIA_BROWSER_PACKAGE
        ) {
            return SessionAccessDecision.REJECT
        }

        if (controllerPackageName == ownPackageName) {
            return SessionAccessDecision.CREATE_OR_RETURN
        }

        return if (hasActiveMedia) {
            SessionAccessDecision.RETURN_EXISTING_ONLY
        } else {
            SessionAccessDecision.REJECT
        }
    }

    fun decideStartCommandGuard(
        isNullIntent: Boolean,
        action: String?,
        hasMedia3SelfIntentUid: Boolean,
        isFirstStartWithoutSession: Boolean,
        isPlaybackOngoing: Boolean,
        hasActiveMedia: Boolean,
        hasInternalAppController: Boolean,
    ): StartCommandGuardDecision {
        if (isNullIntent || hasMedia3SelfIntentUid || isPlaybackOngoing || hasActiveMedia) {
            return StartCommandGuardDecision.NONE
        }

        val isMedia3HandledAction =
            action == ACTION_MEDIA_BUTTON || action == ACTION_MEDIA3_CUSTOM_NOTIFICATION
        if (isFirstStartWithoutSession && isMedia3HandledAction) {
            return StartCommandGuardDecision.NONE
        }

        return if (hasInternalAppController) {
            StartCommandGuardDecision.SATISFY_FGS_AND_KEEP_BOUND
        } else {
            StartCommandGuardDecision.SATISFY_FGS_AND_STOP
        }
    }

    fun shouldStopAfterDisconnect(
        disconnectedIsInternalApp: Boolean,
        remainingInternalAppControllers: Int,
    ): Boolean = disconnectedIsInternalApp && remainingInternalAppControllers == 0

    fun shouldStopOnForegroundStartNotAllowed(
        isPlaybackOngoing: Boolean,
        hasInternalAppController: Boolean,
    ): Boolean = !isPlaybackOngoing && !hasInternalAppController
}
