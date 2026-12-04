// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.rifisfun

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.MethodTarget
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.invoke
import app.reseam.patch.method

val RIF_IS_FUN: CompatiblePackage = "com.andrewshu.android.reddit"("5.6.22")

fun PatchRuntime.userAgent(): MethodTarget {
    val userAgent = resources.id("string", "user_agent")?.toLong() ?: error("string/user_agent missing")
    return method("userAgent") { literals(userAgent); returns(Type.String) }
}
