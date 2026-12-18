// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.action
import app.reseam.patch.settings.text
import app.reseam.patch.settings.toggle

object DrawerSettings : SettingsGroup(XStrings, X_KEYS) {
    val hideDrawerPremium by toggle(default = false, icon = Vector.lucide("crown"))
    val hideDrawerProfile by toggle(default = false, icon = Vector.lucide("user-round"))
    val hideDrawerMoney by toggle(default = false, icon = Vector.lucide("wallet"))
    val hideDrawerCalls by toggle(default = false, icon = Vector.lucide("phone"))
    val hideDrawerCommunities by toggle(default = false, icon = Vector.lucide("users-round"))
    val hideDrawerSports by toggle(default = false, icon = Vector.lucide("trophy"))
    val hideDrawerBookmarks by toggle(default = false, icon = Vector.lucide("bookmark"))
    val hideDrawerArticles by toggle(default = false, icon = Vector.lucide("newspaper"))
    val hideDrawerCommunityNotes by toggle(default = false, icon = Vector.lucide("notebook-pen"))
    val hideDrawerOffline by toggle(default = false, icon = Vector.lucide("hard-drive-download"))
    val hideDrawerLists by toggle(default = false, icon = Vector.lucide("list"))
    val hideDrawerBoost by toggle(default = false, icon = Vector.lucide("rocket"))
    val hideDrawerSpaces by toggle(default = false, icon = Vector.lucide("mic"))
    val hideDrawerMonetization by toggle(default = false, icon = Vector.lucide("badge-dollar-sign"))
    val hideDrawerCreatorStudio by toggle(default = false, icon = Vector.lucide("clapperboard"))
    val hideDrawerAnalytics by toggle(default = false, icon = Vector.lucide("chart-line"))
    val hideDrawerHelpCenter by toggle(default = false, icon = Vector.lucide("circle-question-mark"))
    val hideDrawerFeedback by toggle(default = false, icon = Vector.lucide("message-square-warning"))
    val hideDrawerAccounts by toggle(default = false, icon = Vector.lucide("users"))
    val hideDrawerFollowRequests by toggle(default = false, icon = Vector.lucide("user-plus"))
    val otherDrawerItems by action(icon = Vector.lucide("list-x"))
    val hiddenDrawerItems by text(default = "", multiline = true)
    val seenDrawerItems by text(default = "", multiline = true)
}
