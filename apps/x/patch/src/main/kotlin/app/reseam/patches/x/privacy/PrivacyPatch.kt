// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.privacy

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.methodRef
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.settings.AdvancedSettings
import app.reseam.x.settings.XStrings

val privacy = patch(XPatchStrings.privacy) {
    description(XPatchStrings.privacyDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Advanced, XStrings.sectionPrivacy, AdvancedSettings.blockInstalledAppsScan, AdvancedSettings.disableAdTracking))

    execute {
        gate(AdvancedSettings.blockInstalledAppsScan) {
            installedAppsWork.before { returnValue(call(workerSuccess)) }
        }

        // X, its ads and its analytics all read the advertising ID from this object.
        gate(AdvancedSettings.disableAdTracking) {
            advertisingIdInfo.method("<init>").before {
                param(0).assign(string(DELETED_ADVERTISING_ID))
                param(1).assign(bool(true))
            }
        }
    }
}

// doWork keeps its name: it overrides a WorkManager method.
val installedAppsWorker = klass("installedAppsWorker") { strings("com.anthropic.claude", "com.openai.chatgpt") }
val installedAppsWork = installedAppsWorker.method("doWork") { paramCount(1) }

// Result.success(): the zero-argument WorkManager factory on the worker's own success path.
val workerSuccess = installedAppsWork
    .point { invokeStatic { paramCount(0) }; where { methodRef?.definingClass?.startsWith("Landroidx/work/") == true } }
    .callee("workerSuccess")

// What Android gives apps once the user has deleted the ID.
private const val DELETED_ADVERTISING_ID = "00000000-0000-0000-0000-000000000000"

// Holds the ID and whether the user opted out of ad personalization.
private val advertisingIdInfo = classTarget("advertisingIdInfo") {
    val client = klass("com.google.android.gms.ads.identifier.AdvertisingIdClient").classDef
    bytecode.findClass(client.directMethods.single { it.parameterTypes == listOf(Type.Context) && it.returnType != Type.Void }.returnType)!!
}
