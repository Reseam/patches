// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.account

import app.reseam.patch.alwaysReturn
import app.reseam.patch.patch
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK

val disableForcedLogin =
    patch(TikTokPatchStrings.disableForcedLogin) {
        description(TikTokPatchStrings.disableForcedLoginDescription)
        compatibleWith(TIKTOK)

        execute {
            forcedLoginEnabled.alwaysReturn(false)
            log.info(
                "Login: ${forcedLoginEnabled.descriptor} returns false, so TikTok can be used signed out."
            )

            journeyLoginSkippable.alwaysReturn(true)
            log.info(
                "Login: ${journeyLoginSkippable.descriptor} returns true, so the first-launch sign-up page can be skipped."
            )
        }
    }
