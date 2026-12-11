// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.gms

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.mainActivityCreated
import app.reseam.patches.facebook.core.mainActivityOfDelegate
import app.reseam.patches.gmscore.gmsCoreSupportFor

// The original Facebook Corporation certificate, which Google's servers know the app by.
private const val FACEBOOK_SIGNATURE = "8a3c4b262d721acd49a4bf97d5213199c86fa2b9"


// Redex moved "com.google.android.gms.version" out of it into a string table.
private val playServicesAvailability = method("playServicesAvailability") {
    strings("The meta-data tag in your app's AndroidManifest.xml does not have the right value.  Expected ")
    params(Type.Context, Type.Int)
    returns(Type.Int)
}

// Off by default: Facebook runs on Google Play services, and only phones without them need GmsCore.
val gmsCoreSupport = gmsCoreSupportFor(
    FACEBOOK,
    facebookSettings,
    signature = FACEBOOK_SIGNATURE,
    defaultPackageName = "app.reseam.android.facebook",
    mainActivityCreated,
    settingsPage = FacebookSettingsPages.Advanced,
    enabledByDefault = false,
    availabilityCheck = playServicesAvailability,
    activity = { thisObject.field(mainActivityOfDelegate) },
)
