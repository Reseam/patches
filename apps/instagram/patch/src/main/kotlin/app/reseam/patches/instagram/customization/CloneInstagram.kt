// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.customization

import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.signatureCheck
import app.reseam.patches.meta.CloneStrings
import app.reseam.patches.meta.cloneFor

val cloneInstagram = cloneFor(
    INSTAGRAM,
    "com.instagram.",
    CloneStrings(
        InstagramPatchStrings.cloneInstagram,
        InstagramPatchStrings.cloneInstagramDescription,
        InstagramPatchStrings.cloneInstagramPackageName,
        InstagramPatchStrings.cloneInstagramPackageNameDescription,
        InstagramPatchStrings.cloneInstagramAppName,
        InstagramPatchStrings.cloneInstagramAppNameDescription,
    ),
    defaultPackage = "com.instagram.android.clone",
    defaultName = "Instagram Clone",
) {
    dependsOn(signatureCheck)
}
