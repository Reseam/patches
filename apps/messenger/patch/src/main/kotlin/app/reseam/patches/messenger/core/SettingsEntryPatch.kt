// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.proto
import app.reseam.patch.settings.openSettings
import app.reseam.patches.messenger.MessengerPatchStrings

private const val INTENT = "android.content.Intent"
private const val SLOT = "ReseamSettings"
private const val ACTION = "app.reseam.messenger.OPEN_SETTINGS"
private const val TITLE = "Reseam Settings"

val settingsEntry = patch(MessengerPatchStrings.settingsEntry) {
    description(MessengerPatchStrings.settingsEntryDescription)
    compatibleWith(MESSENGER)
    dependsOn(messengerSettings)

    execute {
        aboutSlot.captureArgumentAs("slots", 0).after {
            capture("slots").callVirtual("java.util.AbstractCollection", "add", proto(Type.Boolean, Type.Object), string(SLOT))
        }
        // Plugins answer null for a slot they don't know, so ours is only ever filled here.
        slotRows.captureAs("rows").after {
            whenTrue(string(SLOT).callVirtual(Type.String, "equals", proto(Type.Boolean, Type.Object), paramOfType(Type.String))) {
                val intent = newInstance(INTENT, proto(Type.Void, Type.String), string(ACTION))
                val row = call(intentRow, intent, staticField(settingsIcon), nullObject, string(TITLE))
                capture("rows").assign(callStatic(IMMUTABLE_LIST, "of", proto(IMMUTABLE_LIST, Type.Object), row))
            }
        }
        rowLaunches.forEach {
            captureArgumentAs("intent", 2).before {
                val action = capture("intent").callVirtual(INTENT, "getAction", proto(Type.String))
                whenTrue(string(ACTION).callVirtual(Type.String, "equals", proto(Type.Boolean, Type.Object), action)) {
                    openSettings()
                    returnVoid()
                }
            }
        }
    }
}

private val settingsSlots = method("settingsSlots") { strings("AboutMeSetting", "PrivacyCenter", "MessengerLogout") }

private val aboutSlot = settingsSlots.point {
    string("AboutMeSetting")
    then { invokeVirtual { name("add") } }
}

private val slotRows = method("slotRows") {
    strings("AppIconSetting")
    hasParam(IMMUTABLE_LIST_BUILDER)
    hasParam(Type.String)
}.point { invokeInterface { params("com.facebook.mig.scheme.interfaces.MigColorScheme", Type.String); returns(IMMUTABLE_LIST) } }
    .next { resultOf() }

private val settingsIcon = iconEnum.enumConstant("SETTINGS")

// The App icon row builds itself with the intent row helper.
private val intentRow = method("appIconRow") { strings("ch_feature_enabled") }
    .point { invokeStatic { hasParam(INTENT); hasParam(iconEnum.descriptor) } }
    .callee("intentRow")

private val rowLaunches = method("rowClick") { strings("ActivityNotFoundException from intent : ", "MeSettingsRowItemFactory") }
    .points { invokeVirtual { params(Type.Context, INTENT); returns(Type.Boolean) } }
