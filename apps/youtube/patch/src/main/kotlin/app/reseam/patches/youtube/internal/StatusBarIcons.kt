// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method

/** Whether the status bar needs dark icons on a color. YouTube answers yes only for colors close to its own white. */
internal val isLightColor = method("isLightColor") {
    flags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    returns(Type.Boolean)
    params(Type.Int)
    literals(0.8.toRawBits())
}
