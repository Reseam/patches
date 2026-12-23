// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.core

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.methods

private val menuCommandResolvers = methods("menu command resolvers") {
    strings("com.google.android.libraries.youtube.rendering.elements.sender_view", "com.google.android.libraries.youtube.innertube.endpoint.tag")
    hasParam("java.util.Map")
    returns(Type.Void)
}

internal val commandClass = classTarget("command") {
    bytecode.findClass(menuCommandResolvers.all.first().parameterTypes.first()) ?: error("The command class is missing")
}
