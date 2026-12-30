// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods

private val presentationStyle = klass("ambient presentation style") {
    strings("CINEMATIC_CONTAINER_PRESENTATION_STYLE_UNKNOWN")
}

private val presentationStyleReader = method("ambient presentation style reader") {
    flags(AccessFlags.STATIC)
    returns(presentationStyle.descriptor)
    paramCount(1)
    custom { parameterTypes.single() != Type.Int }
}

/** Read the colors the server sends for ambient mode: what the glow is drawn on and what it fades into. */
internal val ambientColorReaders = methods("ambient color readers") {
    inClass(klass(presentationStyleReader.owner))
    flags(AccessFlags.STATIC)
    returns(Type.Int)
    custom { Type.Boolean in parameterTypes }
}
