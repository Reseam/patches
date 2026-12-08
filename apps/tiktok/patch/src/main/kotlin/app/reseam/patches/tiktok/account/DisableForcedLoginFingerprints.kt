// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.account

import app.reseam.patch.klass
import app.reseam.patch.method

// Decides by region, A/B group and server settings whether a signed-out user must sign in before
// watching. shouldShowForcedLogin only adds the signed-in check on top of it.
internal val forcedLoginEnabled =
    klass("com.ss.android.ugc.aweme.services.MandatoryLoginService").method("enableForcedLogin")

// The first-launch journey's sign-up page asks this whether to offer Skip; the server's login
// type decides it.
internal val journeyLoginSkippable = method("journeyLoginSkippable") { strings("can show skip") }
