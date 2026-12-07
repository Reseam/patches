// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.klass
import app.reseam.patch.method

internal val forceHdrOff =
    klass("com.ss.android.ugc.aweme.video.simplayer.PlayerConfigImpl").method("isForceHdrOff")
