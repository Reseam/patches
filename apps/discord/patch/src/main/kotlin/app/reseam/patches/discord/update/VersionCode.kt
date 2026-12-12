// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.update

import app.reseam.patch.patch
import app.reseam.patches.discord.core.DISCORD
import app.reseam.patches.universal.setVersionCode

/** Two majors up, so a patched Stable installs over the Alpha builds earlier releases patched and still rises with each Stable. */
internal val stableVersionCode = patch {
    compatibleWith(DISCORD)

    execute { setVersionCode { it + 2000 } }
}
