// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.account

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.classTarget
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TIKTOK_PACKAGE

private const val JSON = "org.json.JSONObject"

// Google Play services and the Facebook app both check TikTok's signing certificate, and refuse
// TikTok's sign-in for any certificate but TikTok's own. The browser sign-in TikTok falls back to
// cannot see the certificate.
val fixLogin =
    patch(TikTokPatchStrings.fixLogin) {
        description(TikTokPatchStrings.fixLoginDescription)
        compatibleWith(TIKTOK)

        execute {
            googlePlayServicesAvailable.alwaysReturn(false)
            facebookAppAllowed.alwaysReturn(false)
            facebookAppTokenAllowed.alwaysReturn(false)
            // TikTok's server gives a renamed app no device ID, which every sign-in needs.
            devicePackage.after {
                param(0)
                    .callVirtual(
                        JSON,
                        "put",
                        proto(JSON, Type.String, Type.Object),
                        string("package"),
                        string(TIKTOK_PACKAGE),
                    )
            }
        }
    }

private val devicePackage =
    method("devicePackage") {
        params(JSON)
        strings("package", "real_package_name")
    }

private val googlePlayServicesAvailable =
    klass("com.bytedance.lobby.google.GoogleAuth").method("isAvailable") {
        returns(Type.Boolean)
    }

private val loginRequestBehavior =
    klass("com.facebook.login.LoginClient\$Request").field("loginBehavior")

private val facebookLoginBehavior =
    classTarget("facebookLoginBehavior") {
        bytecode.findClass(loginRequestBehavior.type)
            ?: error("The Facebook login behavior is missing")
    }

private val facebookAppAllowed =
    facebookLoginBehavior.method("allowsKatanaAuth") { returns(Type.Boolean) }

private val facebookAppTokenAllowed =
    facebookLoginBehavior.method("allowsGetTokenAuth") { returns(Type.Boolean) }
