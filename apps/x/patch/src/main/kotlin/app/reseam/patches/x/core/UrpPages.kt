// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

private val urpPage = klass("urpPage") { strings("UrpPageFragment(page_body=") }

/** Maps the timelines of every server page with tabs: follower lists, Explore, topics. */
val urpTimelines = method("urpTimelines") {
    params(urpPage.descriptor)
    returns(Type.List)
}
