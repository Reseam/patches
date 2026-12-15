// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.core

import app.reseam.anydesk.settings.bindings.SettingsRow
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.openSettings
import app.reseam.patches.anydesk.AnyDeskPatchStrings

private const val TITLE = "Reseam Settings"
private const val ICON = "reseam_settings_icon"
private const val ICON_PATH = "res/drawable/$ICON.xml"

val settingsEntry = patch(AnyDeskPatchStrings.settingsEntry) {
    description(AnyDeskPatchStrings.settingsEntryDescription)
    compatibleWith(ANYDESK)
    dependsOn(anyDeskSettings)

    execute {
        val icon = Resources::class.java.getResourceAsStream("/reseam-settings/$ICON.xml")?.use { it.readBytes() }
            ?: error("reseam-settings/$ICON.xml missing from patch jar resources")
        val iconId = resources.addFile("drawable", ICON, ICON_PATH, icon).toInt()
        settingsItems.after {
            val row = newInstance(
                categoryRow.owner, categoryRow.proto,
                int(iconId), int(0), nullObject, string("s_reseam"), string(TITLE),
            )
            SettingsRow.remember(row)
            capture("items").callVirtual(Type.ArrayList, "add", "(Ljava/lang/Object;)Z", row)
        }
        categorySelected.before { param(1).assign(SettingsRow.skipReseamRows(param(0), param(1))) }
        categoryClicked.before {
            whenTrue(SettingsRow.isReseamRow(param(0), param(1))) {
                param(0).callVirtual("android.widget.AbsListView", "setItemChecked", "(IZ)V", thisObject.field(selectedCategory), bool(true))
                openSettings()
                returnVoid()
            }
        }
    }
}

private val settingsList = method("settingsList") { strings("s_general", "s_identity") }

private val settingsItems = settingsList
    .point { invokeDirect { owner(Type.ArrayList); name("<init>") } }
    .captureArgumentAs("items", 0, Type.ArrayList)

private val identityKey = settingsList.point("identityKey") { string("s_identity") }

private val categoryRow = identityKey.next { invokeDirect { name("<init>") } }.callee("categoryRow")

private val selectedCategory = identityKey
    .next { invokeVirtual { hasParam(Type.ArrayList) } }
    .callee("addCategory")
    .field("selectedCategory") { type(Type.Int) }

private val settingsCategories = klass("com.anydesk.anydeskandroid.gui.fragment.SettingsCategoryFragment")

private val categoryClicked = method("categoryClicked") {
    inClass(settingsCategories)
    params("android.widget.ListView", Type.Int)
}

private val categorySelected = method("categorySelected") {
    inClass(settingsCategories)
    params("android.widget.ListView", Type.Int, Type.Boolean)
}

private object Resources
