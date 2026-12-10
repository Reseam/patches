// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.androidauto

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.androidauto.bindings.MediaClients
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val ANDROID_AUTO = "com.google.android.projection.gearhead"

val allowOtherMediaApps = patch(YouTubeMusicPatchStrings.allowOtherMediaApps) {
    description(YouTubeMusicPatchStrings.allowOtherMediaAppsDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Advanced, YouTubeMusicStrings.sectionAndroidAuto, YouTubeMusicSettings.allowOtherMediaApps))

    execute {
        gate(YouTubeMusicSettings.allowOtherMediaApps) {
            mediaBrowserAllowlist.alwaysReturn(true)
            // The server builds the browse tree for the client type, and only knows the ones the app
            // lists. Other apps get the tree Android Auto gets.
            namedClientType.after {
                whenTrue(MediaClients.isUnknown(capture("type"))) {
                    capture("type").assign(call(clientTypeByName, string(ANDROID_AUTO)))
                }
            }
        }
    }
}

// Whether a calling app may connect to the media browser at all.
private val mediaBrowserAllowlist = method("mediaBrowserAllowlist") {
    strings("isAllowlistedForMediaBrowser failed UID check. Package: %s, UID: %d")
    returns(Type.Boolean)
}

// The client type of a calling app: a few are recognized by package or connection hints, the rest
// by name, which falls back to a new type named after the package.
private val clientType = method("clientType") {
    strings("android.media.browse.ASSISTANT_AT_A_GLANCE")
}

private val clientTypeLookup = clientType
    .point("clientTypeLookup") { invokeStatic { params(Type.String); returns(clientType.returnType) } }

private val clientTypeByName = clientTypeLookup.callee("clientTypeByName")

private val namedClientType = clientTypeLookup.next { resultOf() }.captureAs("type")
