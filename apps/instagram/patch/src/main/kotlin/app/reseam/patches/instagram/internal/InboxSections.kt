// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.internal

import app.reseam.patch.Type
import app.reseam.patch.method

internal const val ACCOUNTS_TO_FOLLOW = "suggested_accounts_to_follow"

internal val inboxSectionShown = method("inboxSectionShown") {
    strings(ACCOUNTS_TO_FOLLOW, "message_suggestions")
    returns(Type.Boolean)
}
