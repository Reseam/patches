// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.account

import app.reseam.patch.alwaysReturn
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK

val disableForcedLogin =
    patch(TikTokPatchStrings.disableForcedLogin) {
        description(TikTokPatchStrings.disableForcedLoginDescription)
        compatibleWith(TIKTOK)

        execute {
            forcedLoginEnabled.alwaysReturn(false)
            journeyLoginSkippable.alwaysReturn(true)
        }
    }

private val forcedLoginEnabled =
    klass("com.ss.android.ugc.aweme.services.MandatoryLoginService").method("enableForcedLogin")

private val journeyLoginSkippable = method("journeyLoginSkippable") { strings("can show skip") }
