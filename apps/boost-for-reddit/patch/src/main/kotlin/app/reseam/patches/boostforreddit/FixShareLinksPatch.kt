// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.boostforreddit

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patches.redditclient.fixShareLinksFor
import app.reseam.patches.redditclient.openLinksThrough

// The flag is the one Boost's deep links pass for a link from another app.
val fixShareLinks = fixShareLinksFor(BOOST_FOR_REDDIT, spoofClient) { openLinksThrough(openLink, { bool(true) }) }

private val openLink = method("openLink") {
    strings("boostforreddit.com/themes")
    params(Type.Context, Type.String, Type.Boolean)
}
