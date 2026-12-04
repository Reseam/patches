// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.boostforreddit

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patches.redditclient.answerRedgifsThroughOkHttp
import app.reseam.patches.redditclient.fixRedgifsFor

// Off, Boost plays Reddit's preview copy of a Redgifs video, which has no sound.
val fixRedgifs = fixRedgifsFor(BOOST_FOR_REDDIT) {
    answerRedgifsThroughOkHttp()
    redgifsApiEnabled.alwaysReturn(true)
}

private val redgifsApiEnabled = method("redgifsApiEnabled") {
    strings("rg_api_enabled")
    returns(Type.Boolean)
}
