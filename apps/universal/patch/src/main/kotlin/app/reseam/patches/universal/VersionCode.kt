// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.PatchRuntime

/** Gives every component the version code [change] makes of its own; split APKs must agree on it. */
fun PatchRuntime.setVersionCode(change: (Int) -> Int) {
    for (name in manifest.components()) {
        val component = manifest.component(name)
        val previous = component.versionCode ?: error("Version code: $name has no versionCode")
        val versionCode = change(previous)
        component.setVersionCode(versionCode)
        log.info("Version code: $name versionCode $previous -> $versionCode.")
    }
}
