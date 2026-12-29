// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.nothingx.watch

import app.reseam.nothingx.settings.NothingXStrings
import app.reseam.nothingx.settings.WatchSettings
import app.reseam.nothingx.watch.bindings.K1Tokens
import app.reseam.patch.patch
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patches.nothingx.NothingXPatchStrings
import app.reseam.patches.nothingx.core.NOTHING_X
import app.reseam.patches.nothingx.core.nothingXSettings
import app.reseam.patches.nothingx.core.settingsEntry

val showK1Tokens = patch(NothingXPatchStrings.showK1Tokens) {
    description(NothingXPatchStrings.showK1TokensDescription)
    compatibleWith(NOTHING_X)
    dependsOn(settingsEntry)
    settings(nothingXSettings, section(NothingXStrings.sectionWatches, WatchSettings.showK1Tokens))

    execute { onAction(WatchSettings.showK1Tokens) { K1Tokens.show(activity) } }
}
