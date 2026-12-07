// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.account

import app.reseam.patch.classTarget
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method

internal val googlePlayServicesAvailable =
    klass("com.bytedance.lobby.google.GoogleAuth").method("isAvailable")

private val loginRequestBehavior =
    klass("com.facebook.login.LoginClient\$Request").field("loginBehavior")

private val facebookLoginBehavior =
    classTarget("facebookLoginBehavior") {
        bytecode.findClass(loginRequestBehavior.type)
            ?: error("The Facebook login behavior is missing")
    }

internal val facebookAppAllowed = facebookLoginBehavior.method("allowsKatanaAuth")

internal val facebookAppTokenAllowed = facebookLoginBehavior.method("allowsGetTokenAuth")
