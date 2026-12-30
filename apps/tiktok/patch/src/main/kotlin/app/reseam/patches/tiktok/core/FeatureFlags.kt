// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.core

import app.reseam.patch.MethodTarget
import app.reseam.patch.klass
import app.reseam.patch.method

/**
 * The method that answers with [flag], a server flag TikTok reads once: the class holding it
 * creates a lazy reader for it in its static initializer.
 */
internal fun lazyFlag(debugName: String, flag: String, type: String): MethodTarget {
    val reader =
        method("${debugName}Reader") {
            name("invoke")
            strings(flag)
        }
    val holder = method("${debugName}Holder") { calls(klass(reader.owner).method("<init>")) }
    return method(debugName) {
        inClass(klass(holder.owner))
        params()
        returns(type)
    }
}
