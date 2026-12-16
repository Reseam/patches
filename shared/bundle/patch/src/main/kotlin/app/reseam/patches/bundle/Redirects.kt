// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.bundle

import app.reseam.patch.BytecodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.descriptor
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.proto
import app.reseam.patch.types.MethodRef

/** Redirects calls to each method on the type of its first parameter, the receiver, to that extension method. */
fun BytecodeScope.redirectInstanceCalls(vararg methods: ExtMethod): Int =
    methods.sumOf { redirectCalls(it.ref.parameterTypes.first(), it.name, it) }

/**
 * Redirects calls to each method on [owner] to that extension method, which takes a supertype of [owner] as its
 * receiver: calls name the type they were made on, such as an interface that extends the receiver's.
 */
fun BytecodeScope.redirectInstanceCalls(owner: String, vararg methods: ExtMethod): Int =
    methods.sumOf { method ->
        val parameters = method.ref.parameterTypes.drop(1).toTypedArray()
        redirectCalls(MethodRef(descriptor(owner), method.name, proto(method.ref.returnType, *parameters)), method)
    }
