// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.facebook.settings.bindings.SettingsEntry
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patches.facebook.FacebookPatchStrings

private val ROW_CONSTRUCTOR = proto(Type.Void, Type.CharSequence, Type.String, Type.String, Type.Int, Type.Int, Type.Long)

val settingsEntry = patch(FacebookPatchStrings.settingsEntry) {
    description(FacebookPatchStrings.settingsEntryDescription)
    compatibleWith(FACEBOOK)
    dependsOn(facebookSettings)

    execute {
        val rowItem = settingsRowTap.parameterTypes[3]

        appEntry { SettingsEntry.init(application) }
        SettingsEntry.newRow.implement {
            returnValue(newInstance(rowItem, ROW_CONSTRUCTOR, param(0), param(1), param(2), param(3), param(4), param(5)))
        }
        settingsRows.after { returnValue(SettingsEntry.withRow(result)) }
        settingsRowTap.before {
            whenTrue(SettingsEntry.isRow(paramOfType(rowItem))) {
                SettingsEntry.open()
                returnVoid()
            }
        }
        // Each logs the row's id as a bookmark impression.
        rowComponentMethods.all
            .filter { rowItem in it.parameterTypes && it.name != settingsRowTap.name }
            .forEach { it.before { whenTrue(SettingsEntry.isRow(paramOfType(rowItem))) { returnVoid() } } }
        wordmarkLogo.after { SettingsEntry.attachLogo(capture("logo")) }
    }
}

private val settingsRows = method("settingsRows") {
    strings("AuxiliaryBookmarksModelFactory")
    returns(IMMUTABLE_LIST)
}

private val settingsRowTap = method("settingsRowTap") {
    strings("SettingsItemComponent", "report_bug_bar_menu")
}

private val rowComponentMethods = methods("rowComponentMethods") {
    inClass(klass(settingsRowTap.owner))
    flags(AccessFlags.STATIC)
    returns(Type.Void)
}
