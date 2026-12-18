// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.PatchRuntime

fun PatchRuntime.stringId(name: String): Long = resourceId("string", name)

fun PatchRuntime.drawableId(name: String): Int = resourceId("drawable", name).toInt()

private fun PatchRuntime.resourceId(type: String, name: String): Long =
    resources.id(type, name)?.toLong() ?: error("$type/$name missing")
