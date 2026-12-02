// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.patch.patch
import app.reseam.patches.screenshots.clearSecureFlags

val allowScreenshots = patch(UniversalPatchStrings.allowScreenshots) {
    description(UniversalPatchStrings.allowScreenshotsDescription)

    execute {
        log.info("Cleared the secure flag at ${clearSecureFlags()} call sites")
    }
}
