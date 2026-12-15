// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.prompts

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.mainActivity

val hideAddressBookLogoutNotice = patch(AnyDeskPatchStrings.hideAddressBookLogoutNotice) {
    description(AnyDeskPatchStrings.hideAddressBookLogoutNoticeDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionPrompts, AnyDeskSettings.hideAddressBookLogoutNotice))

    execute {
        gate(AnyDeskSettings.hideAddressBookLogoutNotice) {
            addressBookLogoutNotice.alwaysReturn()
        }
    }
}

private val addressBookLogoutNotice = method("addressBookLogoutNotice") {
    inClass(mainActivity)
    strings("ad.abook.free_user_limit.logout.title.needs_review_by_legal.android")
}
