// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.search

import app.reseam.facebook.search.bindings.SearchModules
import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.skipWhen
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.IMMUTABLE_LIST

// Every search results page turns the server's modules into its list here.
val searchModuleFilter = patch {
    compatibleWith(FACEBOOK)

    execute {
        searchModuleAdd.captureArgumentAs("module", 1).skipWhen {
            val module = capture("module").cast(searchModules.owner)
            SearchModules.hides(module.call(searchModuleIsAd), module.call(searchModuleRole))
        }
    }
}

private val searchRole = klass("searchRole") { strings("AUTHORITATIVE_POSTS", "ASSISTANT_QNA") }

private val searchModules = method("searchModules") {
    flags(AccessFlags.STATIC)
    params(IMMUTABLE_LIST)
    returns(IMMUTABLE_LIST)
    calls { returns(searchRole.descriptor) }
}

private val searchModuleAdd = searchModules.point { invokeVirtual { name("add") } }

private val searchModuleRole = method("searchModuleRole") {
    inClass(klass(searchModules.owner))
    params()
    returns(searchRole.descriptor)
}

private val searchModuleIsAd = method("searchModuleIsAd") {
    inClass(klass(searchModules.owner))
    params()
    returns(Type.Boolean)
    accesses { type("com.google.common.collect.ImmutableSet") }
}
