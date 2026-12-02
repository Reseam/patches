// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Presence")

package app.reseam.messenger.privacy

import app.reseam.messenger.settings.GhostSettings
import app.reseam.runtime.Export
import org.json.JSONObject

@Export
fun putAvailability(settings: JSONObject, key: String, available: Boolean): JSONObject =
    settings.put(key, available && !GhostSettings.appearOffline.value)

// Idle keeps the session alive without showing you as active.
@Export
fun reportedStatus(status: Enum<*>?): Enum<*>? {
    if (status?.name != "ACTIVE" || !GhostSettings.appearOffline.value) return status
    return status.declaringJavaClass.enumConstants.first { it.name == "IDLE" }
}
