// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

/** The request families whose client context a patch can rewrite. */
enum class ClientContextEndpoint { BROWSE, SEARCH, REEL, GUIDE, SETTINGS, CONFIG }

val browseEndpointParent = method("browseEndpointParent") {
    strings("browseId")
    params()
    returns(Type.String)
}

internal val browseIdField = browseEndpointParent.point("browse id label") { string("browseId") }
    .next { invokeVirtual { params(Type.String, Type.String) } }
    .writer(2)
    .field("browse id field")

internal val continuationField = browseEndpointParent.point("continuation label") { string("continuation") }
    .next { invokeVirtual { params(Type.String, Type.String) } }
    .writer(2)
    .field("continuation field")

val searchEndpointParent = method("searchEndpointParent") {
    strings("searchFormData")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns(Type.String)
    calls { name("toByteArray"); returns("[B") }
}

// Discover the request family actually shipped by this APK. Constructors distinguish
// endpoint implementations from other references to these routes (such as allowlists).
val reelEndpoints = methods("reelEndpoints") {
    stringsStartingWith("reel/")
    name("<init>")
}

val guideEndpoint = method("guideEndpoint") {
    strings("guide")
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns(Type.Void)
}

// Takes the same request services as the guide, which tells it from the unrelated constructors that name "config".
val configEndpoint = method("configEndpoint") {
    strings("config")
    name("<init>")
    param(0, guideEndpoint.parameterTypes.first())
}

private val settingsEndpoint = method("settingsEndpoint") {
    strings("account/get_setting")
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns(Type.Void)
}

internal fun endpointSources(endpoint: ClientContextEndpoint): List<MethodTarget> = when (endpoint) {
    ClientContextEndpoint.BROWSE -> listOf(browseEndpointParent)
    ClientContextEndpoint.SEARCH -> listOf(searchEndpointParent)
    ClientContextEndpoint.REEL -> reelEndpoints.all
    ClientContextEndpoint.GUIDE -> listOf(guideEndpoint)
    ClientContextEndpoint.SETTINGS -> listOf(settingsEndpoint)
    ClientContextEndpoint.CONFIG -> listOf(configEndpoint)
}
