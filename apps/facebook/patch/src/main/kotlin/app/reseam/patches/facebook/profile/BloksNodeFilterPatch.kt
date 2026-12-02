// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.profile

import app.reseam.facebook.profile.bindings.BloksNodes
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patches.facebook.core.FACEBOOK

private const val SPARSE_ARRAY = "Landroid/util/SparseArray;"

// Server-drawn parts of profiles, Pages and the Menu are Bloks nodes; dropping a node from its parent's children hides it.
val bloksNodeFilter = patch {
    compatibleWith(FACEBOOK)

    execute {
        val nodes = nodeAttributeWrites.all.map { it.owner }
        log.info("Filtering the children of Bloks nodes: ${nodes.joinToString()}")
        BloksNodes.attributes.implement {
            nodes.forEach { node -> whenInstanceOf(param(0), node) { returnValue(param(0).cast(node).fieldOfType(SPARSE_ARRAY)) } }
            returnNull()
        }
        nodes.forEach { node ->
            klass(node).methods { params(Type.Int); returns(Type.List) }.forEach {
                after { returnValue(BloksNodes.children(result)) }
            }
        }
        attributeTrees.after { BloksNodes.rememberActions(result) }
    }
}

// The interpreter's and the parsed layout's node classes both keep their attributes in a SparseArray.
internal val nodeAttributeWrites = methods("bloksNodeAttributeWrites") {
    name("put")
    params(Type.Int, Type.Object)
    returns(Type.Void)
    custom { classDef.instanceFields.any { it.fieldType == SPARSE_ARRAY } }
}

// Maps each GraphQL attribute name of a Bloks layout to its tree.
private val attributeTrees = method("bloksAttributeTrees") {
    calls(method("bloksCategory") { strings("bloks_category_key") })
    returns(Type.Map)
}

