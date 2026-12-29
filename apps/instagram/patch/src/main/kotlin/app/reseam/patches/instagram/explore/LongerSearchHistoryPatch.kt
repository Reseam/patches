// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.explore

import app.reseam.instagram.search.bindings.RecentSearches
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.InteractionSettings
import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.FUNCTION0
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.signatureCheck

private const val RECENT_SEARCHES = "com.instagram.search.typeahead.data.RecentSearchDataSource"

val longerSearchHistory = patch(InstagramPatchStrings.longerSearchHistory) {
    description(InstagramPatchStrings.longerSearchHistoryDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Social, InstagramStrings.sectionSocial, InteractionSettings.longerSearchHistory))

    execute {
        gate(InteractionSettings.longerSearchHistory) {
            storesReplaced.forEach {
                captureArgumentAs("store", 0).captureArgumentAs("fromServer", 1, Type.List).before {
                    val store = capture("store")
                    capture("fromServer").assign(
                        RecentSearches.withEarlier(capture("fromServer"), store.field(entries), store.fieldOfType(Type.Int)),
                    )
                }
            }
            // The server's own order puts every search it doesn't know first. Without it they are sorted by date.
            usesServerOrder.after { capture("usesServerOrder").assign(bool(false)) }
        }
    }
}

private val searchesReceived = method("searchesReceived") {
    strings("recent_items_last_sycned_timestamp_ms")
    params(Type.Object)
    returns(Type.Void)
}

private val saveSearches = searchesReceived
    .point { invokeStatic { params(USER_SESSION, Type.List); returns(Type.Void) } }
    .callee("saveSearches")

private val storesReplaced = saveSearches.points("storesReplaced") { invokeVirtual { params(Type.List); returns(Type.Void) } }

private val replaceStore = saveSearches
    .point { invokeVirtual { params(Type.List); returns(Type.Void) } }
    .callee("replaceStore")

private val entries = replaceStore.point { invokeInterface { name("clear") } }.writer(0).field("entries")

private val usesServerOrder = method("recentSearches") {
    inClass(klass(RECENT_SEARCHES))
    returns(Type.List)
    calls { params(FUNCTION0); returns(Type.Boolean) }
}.point { invokeStatic { params(FUNCTION0); returns(Type.Boolean) } }
    .next { opcode(Opcode.MOVE_RESULT) }
    .captureAs("usesServerOrder", Type.Boolean)
