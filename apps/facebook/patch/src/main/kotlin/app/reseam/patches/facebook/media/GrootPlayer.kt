// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.media

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

// FbGrootPlayer, the player behind feed videos, Reels and stories.
internal val videoBound = method("videoBound") { strings("FbGrootPlayerLifecycleMarkerLogger.logBindVideoSources") }

internal val grootPlayer get() = klass(videoBound.owner)

internal val speedSetter = method("speedSetter") {
    inClass(grootPlayer)
    params(Type.Float)
    returns(Type.Void)
}

internal val playerPlay = method("playerPlay") { strings("videoState is liveWithRtcCallOngoing") }
