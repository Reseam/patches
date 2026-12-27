// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.login

import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.mainActivityOnCreate
import app.reseam.patches.x.core.xSettings
import app.reseam.x.login.bindings.LoginTransfer
import app.reseam.x.settings.AdvancedSettings
import app.reseam.x.settings.XStrings

val loginTransfer = patch(XPatchStrings.loginTransfer) {
    description(XPatchStrings.loginTransferDescription)
    compatibleWith(X)
    enabledByDefault(false)
    settings(xSettings, section(XSettingsPages.Advanced, XStrings.sectionLogin, AdvancedSettings.showImportOnLaunch, AdvancedSettings.exportLogin))

    execute {
        appEntry { LoginTransfer.init(application) }
        onAction(AdvancedSettings.exportLogin) { LoginTransfer.copyLogin(activity) }
        // Import belongs where you land when signed out; settings need a login.
        mainActivityOnCreate.after { LoginTransfer.offerImport(thisObject) }
        addExistingAccount.after { LoginTransfer.offerAnotherAccount() }
    }
}

private val addExistingAccount = method("addExistingAccount") { strings("account_switcher", "add_account") }
