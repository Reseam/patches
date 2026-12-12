// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.patch

val disablePlayStoreUpdates = patch(UniversalPatchStrings.disablePlayStoreUpdates) {
    description(UniversalPatchStrings.disablePlayStoreUpdatesDescription)

    execute {
        // Google Play accepts version codes up to 2100000000, below Android's signed Int maximum.
        setVersionCode { Int.MAX_VALUE }
    }
}
