// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.coexist

import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.meta.CloneStrings
import app.reseam.patches.meta.cloneFor

// Off by default: Facebook often comes preinstalled, and only then is a second copy needed.
val cloneFacebook = cloneFor(
    FACEBOOK,
    "com.facebook.",
    CloneStrings(
        FacebookPatchStrings.cloneFacebook,
        FacebookPatchStrings.cloneFacebookDescription,
        FacebookPatchStrings.cloneFacebookPackageName,
        FacebookPatchStrings.cloneFacebookPackageNameDescription,
        FacebookPatchStrings.cloneFacebookAppName,
        FacebookPatchStrings.cloneFacebookAppNameDescription,
    ),
    defaultPackage = "com.facebook.katana.clone",
    defaultName = "Facebook Clone",
) {
    dependsOn(signatureCheck)
    enabledByDefault(false)
}
