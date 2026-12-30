// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.method
import app.reseam.patch.point

val miniplayerRendererExtension = method("miniplayer renderer extension") {
    name("<clinit>")
    literals(207720144L)
}

val miniplayerRenderer = miniplayerRendererExtension.point {
    invokeStatic { name("newSingularGeneratedExtension") }
}.writer(1).field()
