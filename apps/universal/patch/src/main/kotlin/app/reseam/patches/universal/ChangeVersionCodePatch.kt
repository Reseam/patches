// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.patch

val changeVersionCode = patch(UniversalPatchStrings.changeVersionCode) {
    description(UniversalPatchStrings.changeVersionCodeDescription)

    val versionCodeOption = stringOption(
        "versionCode",
        title = UniversalPatchStrings.changeVersionCodeVersionCode,
        description = UniversalPatchStrings.changeVersionCodeVersionCodeDescription,
    )

    execute {
        val chosen = options.getOrNull(versionCodeOption)?.trim()?.takeIf { it.isNotEmpty() }
            ?: error("Version code: no version code was given")
        // Android stores the version code as a signed Int and refuses negative ones.
        val versionCode = chosen.toIntOrNull()?.takeIf { it > 0 }
            ?: error("Version code: '$chosen' is not a whole number from 1 to ${Int.MAX_VALUE}")

        // Split APKs must agree on the version code, so every component's manifest gets it.
        for (name in manifest.components()) {
            val component = manifest.component(name)

            val previousVersionCode =
                component.versionCode ?: error("Version code: $name has no versionCode")

            component.setVersionCode(versionCode)
            log.info("Version code: $name versionCode $previousVersionCode -> $versionCode.")
        }
    }
}
