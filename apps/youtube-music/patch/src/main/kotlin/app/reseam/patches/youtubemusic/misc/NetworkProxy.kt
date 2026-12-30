// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.misc

import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.network.bindings.NetworkProxy
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private const val CONNECTIVITY_MANAGER = "android.net.ConnectivityManager"
private const val PROXY_INFO = "android.net.ProxyInfo"

val networkProxy = patch(YouTubeMusicPatchStrings.networkProxy) {
    description(YouTubeMusicPatchStrings.networkProxyDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(youTubeMusicSettings, section(YouTubeMusicSettingsPages.Advanced, YouTubeMusicStrings.sectionNetwork, YouTubeMusicSettings.networkProxy))

    execute {
        appEntry { NetworkProxy.initialize() }
        proxyLookups.forEach {
            next { resultOf(PROXY_INFO) }.captureAs("proxy", PROXY_INFO).after {
                capture("proxy").assign(NetworkProxy.networkProxy(capture("proxy")))
            }
        }
    }
}

private val proxyLookups = methods("network proxy lookups") {
    calls { owner(CONNECTIVITY_MANAGER); name("getDefaultProxy") }
}.points("network proxy lookup") { invokeVirtual { owner(CONNECTIVITY_MANAGER); name("getDefaultProxy") } }
