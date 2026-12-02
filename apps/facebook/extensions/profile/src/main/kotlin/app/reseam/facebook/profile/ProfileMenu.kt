// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ProfileMenu")

package app.reseam.facebook.profile

import app.reseam.facebook.settings.ProfileSettings
import app.reseam.runtime.Export
import com.facebook.graphservice.interfaces.Tree

internal val ACTION_TYPE = "profile_action_type".hashCode()

private val verifiedAndProfessional = setOf(
    "META_VERIFIED",
    "META_ONE",
    "PROFESSIONAL_MODE_ONBOARDING",
    "PROFESSIONAL_MODE_ONBOARDING_UPSELL",
)

// The flat row list is a mutable ArrayList; filtering it in place keeps every register's type as it was.
@Export
fun removeHidden(rows: List<Any?>?) {
    if (rows is ArrayList<Any?> && ProfileSettings.hideVerifiedRows.value) {
        rows.removeAll { (it as? Tree)?.getString(ACTION_TYPE) in verifiedAndProfessional }
    }
}
