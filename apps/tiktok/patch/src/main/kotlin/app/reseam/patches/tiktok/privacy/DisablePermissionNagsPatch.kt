// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.privacy

import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.permissions.bindings.PermissionNags
import app.reseam.tiktok.settings.PermissionSettings
import app.reseam.tiktok.settings.TikTokStrings

val disablePermissionNags =
    patch(TikTokPatchStrings.disablePermissionNags) {
        description(TikTokPatchStrings.disablePermissionNagsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Privacy,
                TikTokStrings.sectionPermissionRequests,
                PermissionSettings.stopNotificationRequests,
                PermissionSettings.stopContactsRequests,
                PermissionSettings.stopLocationRequests,
                PermissionSettings.stopMediaRequests,
                PermissionSettings.stopNearbyDevicesRequests,
                PermissionSettings.stopCameraRequests,
                PermissionSettings.stopMicrophoneRequests,
            ),
        )

        execute {
            requestStart.before {
                val permissions =
                    thisObject.fieldOfType(requestConfig.descriptor).fieldOfType("java.util.ArrayList")
                whenTrue(PermissionNags.skipRequest(permissions)) {
                    param(0).call(requestCanceled)
                    returnVoid()
                }
            }
            log.info(
                "Permission nags: ${requestStart.descriptor} leaves out stopped permissions and cancels a request with none left."
            )
        }
    }
