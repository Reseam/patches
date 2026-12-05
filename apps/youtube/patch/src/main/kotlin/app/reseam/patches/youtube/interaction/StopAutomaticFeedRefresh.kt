// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.YouTubeStrings

// Schedules the server's reload command for when the feed's time to live runs out; true reloads at once.
private val reloadTimer = method("feed reload timer") {
    params(Type.Boolean)
    returns(Type.Void)
    calls { owner("java.lang.Math"); name("max"); params(Type.Long, Type.Long) }
    calls { owner("java.util.concurrent.ScheduledExecutorService"); name("schedule") }
}

private val feedPage = classTarget("feed page") {
    requireNotNull(bytecode.findClass(reloadTimer.owner)) { "The feed page class is missing" }
}

// Coming back to a feed reloads it once the clock has passed its expiry.
private val feedResumed = method("feed resumed") {
    inClass(feedPage)
    params()
    returns(Type.Void)
    opcode(Opcode.CMP_LONG)
    custom { instructions.any { it.opcode == Opcode.INVOKE_SUPER && it.methodRef?.name == name } }
}

val stopAutomaticFeedRefresh = patch(YouTubePatchStrings.stopAutomaticFeedRefresh) {
    description(YouTubePatchStrings.stopAutomaticFeedRefreshDescription)
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Feed, YouTubeStrings.sectionFeed, FeedSettings.stopAutomaticFeedRefresh))

    execute {
        gate(FeedSettings.stopAutomaticFeedRefresh) {
            reloadTimer.before { whenFalse(param(0)) { returnVoid() } }
            feedResumed.point("feed expiry") {
                field { type(Type.Long) }
                then(within = 12) { opcode(Opcode.CMP_LONG) }
            }.previous { field { type(Type.Long) } }
                .captureAs("expiry", Type.Long)
                .after { capture("expiry").assign(long(Long.MAX_VALUE)) }
        }
    }
}
