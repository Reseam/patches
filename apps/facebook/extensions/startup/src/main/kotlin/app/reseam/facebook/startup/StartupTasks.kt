// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("StartupTasks")

package app.reseam.facebook.startup

import android.os.Build
import app.reseam.runtime.Export

// They mprotect Facebook's ARM code, which an x86 CPU's ARM translator can't run that way.
private val translationUnsafe = listOf("MprotectCode", "MprotectCodeLaterInit")

@Export
fun skipped(tasks: Set<String>?): Set<String>? {
    val abis = Build.SUPPORTED_ABIS
    val translatedArm = abis.firstOrNull()?.startsWith("x86") == true && abis.any { it.startsWith("arm") }
    return if (translatedArm) tasks.orEmpty() + translationUnsafe else tasks
}
