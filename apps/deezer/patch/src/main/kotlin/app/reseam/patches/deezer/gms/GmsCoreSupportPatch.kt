// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.gms

import app.reseam.patches.deezer.core.DEEZER
import app.reseam.patches.deezer.core.DEEZER_SIGNATURE
import app.reseam.patches.deezer.core.deezerSettings
import app.reseam.patches.deezer.core.launcherOnCreate
import app.reseam.patches.gmscore.gmsCoreSupportFor
import app.reseam.patches.gmscore.credentialManagerSignIn

val gmsCoreSupport = gmsCoreSupportFor(
    DEEZER,
    deezerSettings,
    signature = DEEZER_SIGNATURE,
    defaultPackageName = "app.reseam.android.deezer",
    launcherOnCreate,
) { credentialManagerSignIn() }
