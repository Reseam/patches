// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patches.bundle.reseamLogoId
import app.reseam.patches.x.XPatchStrings
import app.reseam.x.settings.bindings.OpenReseamSettings

val drawerEntry = patch(XPatchStrings.drawerEntry) {
    description(XPatchStrings.drawerEntryDescription)
    compatibleWith(X)
    dependsOn(settingsEntry)

    execute {
        val logoId = reseamLogoId()
        val label = drawerLabel()
        val icon = drawerIcon()
        val settingsItem = drawerItem("drawer_settings_title")
        // The footer (Settings, Help Center) looks up each item's label and icon, then draws a row with them.
        // It is a (Composer, Int) lambda; the large-screen More menu does the same lookups in a merged three-argument one.
        val footer = method("drawerFooter") {
            calls(label)
            calls(icon)
            paramCount(2)
        }
        val item = footer.reserveLocal("drawerItem", label.parameterTypes[0])
        val iconLookup = footer.point { calls(icon) }.captureArgumentAs("item", 0)
        iconLookup.before { local(item).assign(capture("item")) }
        val rowCall = iconLookup
            .next { invokeStatic { hasParam(xIcon.descriptor); hasParam(Type.String); hasParam(FUNCTION0) } }
        val row = rowCall.callee("drawerFooterRow")
        rowCall.captureArguments(row).after {
            whenEqual(local(item), staticField(settingsItem)) {
                val reseamRow = capturedArguments(row)
                    .with(row, Type.String, string(RESEAM_SETTINGS))
                    .with(row, xIcon.descriptor, newInstance(xIcon.descriptor, "(IZ)V", int(logoId), bool(false)))
                    .with(row, FUNCTION0, newInstance(OpenReseamSettings.descriptor))
                call(row, *reseamRow.toTypedArray())
            }
        }
    }
}
