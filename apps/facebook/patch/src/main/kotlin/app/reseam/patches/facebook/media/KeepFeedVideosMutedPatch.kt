// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.facebook.media.bindings.FeedSound
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.PlaybackSettings
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

val keepFeedVideosMuted = patch(FacebookPatchStrings.keepFeedVideosMuted) {
    description(FacebookPatchStrings.keepFeedVideosMutedDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Video, FacebookStrings.sectionPlayback, PlaybackSettings.keepMuted))

    execute {
        gate(PlaybackSettings.keepMuted) {
            restoreVolumeOnRebind.alwaysReturn(false)
            listOf(feedSoundChange, feedSoundSession).forEach {
                it.before { paramOfType(Type.Boolean).assign(FeedSound.sound(param(0), paramOfType(Type.Boolean))) }
            }
        }
    }
}

// Whether a video player bound to the next video gets the sound of the one before.
private val restoreVolumeOnRebind = method("restoreVolumeOnRebind") { name("shouldRestoreVolumeOnRebind") }

// Why the feed's sound changed, an enum named BY_USER, BY_AUTOPLAY and so on.
private val soundReason = klass("soundReason") { strings("android_initiated", "user_gesture") }

// The one sound state feed videos, Reels and stories share. Both setters take the reason first.
private val feedSoundChange = method("feedSoundChange") {
    params(soundReason.descriptor, Type.String, Type.Boolean)
    returns(Type.Void)
    opcode(Opcode.IPUT_BOOLEAN)
}

private val feedSoundSession = method("feedSoundSession") {
    inClass(klass(feedSoundChange.owner))
    params(soundReason.descriptor, Type.Boolean)
    returns(Type.Void)
}
