// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.x.XPatchStrings
import app.reseam.x.settings.bindings.OpenReseamSettings

val drawerEntry = patch(XPatchStrings.drawerEntry) {
    description(XPatchStrings.drawerEntryDescription)
    compatibleWith(X)
    dependsOn(settingsEntry)

    execute {
        val logoId = reseamLogoId()
        val settingsTitle = resources.id("string", "drawer_settings_title")?.toLong() ?: error("string/drawer_settings_title missing")
        // X names an item by comparing it with each item object, Settings' just before loading Settings' title.
        val label = method("drawerLabel") {
            literals(settingsTitle)
            returns(Type.String)
        }
        val settingsItem = label.point { literal(settingsTitle) }
            .previous { opcode(Opcode.SGET_OBJECT) }
            .field("drawerSettingsItem")
        val icon = method("drawerIcon") {
            param(0, label.parameterTypes[0])
            returns(xIcon.descriptor)
        }
        // The footer (Settings, Help Center) looks up each item's label and icon, then draws a row with them.
        // It is a (Composer, Int) lambda; the large-screen More menu does the same lookups in a merged three-argument one.
        val footer = method("drawerFooter") {
            calls(label)
            calls(icon)
            paramCount(2)
        }
        val rowCall = footer.point { calls(icon) }
            .captureArgumentAs("item", 0)
            .next { invokeStatic { hasParam(xIcon.descriptor); hasParam(Type.String); hasParam(FUNCTION0) } }
        val row = rowCall.callee("drawerFooterRow")
        // Repeats the Settings row's call with Reseam's title, icon and action.
        row.parameterTypes.indices.fold(rowCall) { point, i -> point.captureArgumentAs("argument$i", i) }.after {
            val arguments = row.parameterTypes.mapIndexed { i, type ->
                when (type) {
                    Type.String -> string(RESEAM_SETTINGS)
                    xIcon.descriptor -> newInstance(xIcon.descriptor, "(IZ)V", int(logoId), bool(false))
                    FUNCTION0 -> newInstance(OpenReseamSettings.descriptor)
                    else -> capture("argument$i")
                }
            }
            whenEqual(capture("item"), staticField(settingsItem)) { call(row, *arguments.toTypedArray()) }
        }
    }
}
