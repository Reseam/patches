// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.account

import app.reseam.patch.alwaysReturn
import app.reseam.patch.patch
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK

// Google Play services and the Facebook app both check TikTok's signing certificate, and refuse
// TikTok's sign-in for any certificate but TikTok's own. The browser sign-in TikTok falls back to
// cannot see the certificate.
val fixLogin =
    patch(TikTokPatchStrings.fixLogin) {
        description(TikTokPatchStrings.fixLoginDescription)
        compatibleWith(TIKTOK)

        execute {
            googlePlayServicesAvailable.alwaysReturn(false)
            log.info(
                "Login: ${googlePlayServicesAvailable.descriptor} returns false, so Google sign-in uses the browser."
            )

            facebookAppAllowed.alwaysReturn(false)
            log.info(
                "Login: ${facebookAppAllowed.descriptor} returns false, so Facebook sign-in skips the Facebook app."
            )

            facebookAppTokenAllowed.alwaysReturn(false)
            log.info(
                "Login: ${facebookAppTokenAllowed.descriptor} returns false, so Facebook sign-in skips the app's token."
            )
        }
    }
