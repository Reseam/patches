// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.playback

import app.reseam.patch.klass
import app.reseam.patch.method

private const val SIM_MODEL = "com.ss.android.ugc.playerkit.simapicommon.model"

internal val simVideoBitRates = klass("$SIM_MODEL.SimVideo").method("setBitRate")

internal val simVideoUrlBitRates = klass("$SIM_MODEL.SimVideoUrlModel").method("setBitRate")
