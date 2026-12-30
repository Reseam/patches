// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.nothingx.account

import app.reseam.patch.patch
import app.reseam.patches.gmscore.legacyKeyringSignIn
import app.reseam.patches.nothingx.NothingXPatchStrings
import app.reseam.patches.nothingx.core.NOTHING_X
import app.reseam.patches.nothingx.core.nothingXSettings

val signInWithGoogle = patch(NothingXPatchStrings.signInWithGoogle) {
    description(NothingXPatchStrings.signInWithGoogleDescription)
    compatibleWith(NOTHING_X)
    dependsOn(nothingXSettings)

    execute { legacyKeyringSignIn() }
}
