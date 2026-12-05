// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.player

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.settings.PlayerSettings
import app.reseam.youtube.settings.YouTubeStrings

val disableInactivityPause = patch(YouTubePatchStrings.disableInactivityPause) {
    description(YouTubePatchStrings.disableInactivityPauseDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Player, YouTubeStrings.sectionPlayer, PlayerSettings.disableInactivityPause))

    execute {
        gate(PlayerSettings.disableInactivityPause) {
            inactivityPromptTimer.alwaysReturn()
        }
    }
}

// The "still watching" message keeps no names, only its protobuf schema, the same on every release.
private val inactivityPrompt = klass("inactivity prompt") {
    strings(INACTIVITY_PROMPT_SCHEMA)
}

// Every route to the prompt schedules it here, after the message's delay without input.
private val inactivityPromptTimer = method("inactivity prompt timer") {
    params(inactivityPrompt.descriptor)
    returns(Type.Void)
    calls { owner("android.os.Handler"); name("postDelayed") }
}

private const val INACTIVITY_PROMPT_SCHEMA = "\u0001\u000f\u0000\u0001\u0001\u0014\u000f\u0000\u0001\u0008\u0001\u1002\u0000\u0003\u1409\n\u0004\u1409\u000b\u0005\u100b\u0003\u0006\u1409\u000c\u0007\u1409\u000e\n\u1409\r\u000b\u1004\u0001\r\u041b\u000e\u180c\u0004\u000f\u1002\u0005\u0011\u1409\u0010\u0012\u1007\u0007\u0013\u100b\u0002\u0014\u1409\u000f"
