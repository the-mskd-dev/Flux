package com.mskd.flux.utils

object Constants {

    object TMDB {
        const val IMAGE_LARGE = "https://image.tmdb.org/t/p/original"
        const val IMAGE = "https://image.tmdb.org/t/p/w300"
        const val IMAGE_GALLERY_POSTER = "https://image.tmdb.org/t/p/w342"
        const val IMAGE_GALLERY_BACKDROP = "https://image.tmdb.org/t/p/w780"
        const val IMAGE_LOGO = "https://image.tmdb.org/t/p/w500"

        const val LOG_IN = "https://www.themoviedb.org/login?to=read_me&redirect=%2Fdocs%2Fgetting-started"

        const val WEBSITE = "https://www.themoviedb.org/"
        const val SIGN_UP = "https://www.themoviedb.org/signup"
        const val GET_API_TOKEN = "https://www.themoviedb.org/settings/api"

    }

    object CONTACT {
        const val MAIL = "the.masked.dev@proton.me"
        const val GITHUB = "https://github.com/the-mskd-dev/Flux"

        const val X = "https://x.com/themskddev"
        const val RELEASES = "https://github.com/the-mskd-dev/Flux/releases"
        const val ISSUES = "https://github.com/the-mskd-dev/Flux/issues"
        const val BUY_COFFEE = "https://buymeacoffee.com/the.masked.dev"
        // TODO: Replace with the real Play Store link once available
        const val PLAY_STORE = "https://play.google.com/store/apps/details?id=com.mskd.flux.playstore"
        const val SPONSOR = "https://github.com/sponsors/the-mskd-dev/"
    }

    object PLAYER {
        const val PROGRESS_THRESHOLD = 0.92

        /** Speed while pressing and holding the video. */
        const val BOOST_SPEED = 2f

        /** Selectable Playback speeds: 0.25x to 2x by steps of 0.25. */
        val PLAYBACK_SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

        /** One press of the Subtitle delay control. */
        const val SUBTITLE_DELAY_STEP_MS = 100L

        /** How long buffering lasts before the spinner shows, so that short seeks do not flash it. */
        const val SPINNER_DELAY_MS = 500L
    }

}