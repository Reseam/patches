// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.tracking

import app.reseam.messenger.settings.MessengerStrings
import app.reseam.messenger.settings.TrackingSettings
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck

val blockAdTracking = patch(MessengerPatchStrings.blockAdTracking) {
    description(MessengerPatchStrings.blockAdTrackingDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(messengerSettings, section(MessengerSettingsPages.Privacy, MessengerStrings.sectionTracking, TrackingSettings.blockAdTracking))

    execute {
        gate(TrackingSettings.blockAdTracking) {
            attributionUpload.alwaysReturn()
            // What Android reports once the user deletes the advertising ID.
            advertisingIdInfo.before {
                returnValue(newInstance(AD_ID_INFO, proto(Type.Void, Type.String, Type.Boolean), string(NO_ADVERTISING_ID), bool(true)))
            }
        }
    }
}

private const val AD_ID_CLIENT = "com.google.android.gms.ads.identifier.AdvertisingIdClient"
private const val AD_ID_INFO = "$AD_ID_CLIENT\$Info"
private const val NO_ADVERTISING_ID = "00000000-0000-0000-0000-000000000000"

// Every read of the advertising ID goes through the client's one static lookup.
private val advertisingIdInfo = method("advertisingIdInfo") {
    inClass(klass(AD_ID_CLIENT))
    params(Type.Context)
    returns(AD_ID_INFO)
}

private val attributionUpload = method("attributionUpload") { strings("previous_advertiser_id") }
