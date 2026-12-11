// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.gms

import app.reseam.patches.gmscore.adaptGoogleLibraries
import app.reseam.patches.gmscore.gmsCoreSupportFor
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.musicActivityOnCreate
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings

// The certificate the app shipped with before Google rotated its key; servers still know it by it.
val gmsCoreSupport = gmsCoreSupportFor(
    YOUTUBE_MUSIC,
    youTubeMusicSettings,
    signature = "afb0fed5eeaebdd86f56a97742f4b6b33ef59875",
    defaultPackageName = "app.reseam.android.apps.youtube.music",
    musicActivityOnCreate,
    settingsPage = YouTubeMusicSettingsPages.Advanced,
) {
    adaptGoogleLibraries(YOUTUBE_MUSIC.name)
}
