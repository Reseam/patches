// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.core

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
import app.reseam.patches.bundle.addSettingsIcon

private const val TITLE = "Reseam Settings"
private const val ROW_POSITION = 0

val settingsEntry = patch(AnyDeskPatchStrings.settingsEntry) {
    description(AnyDeskPatchStrings.settingsEntryDescription)
    compatibleWith(ANYDESK)
    dependsOn(anyDeskSettings)

    execute {
        val iconId = addSettingsIcon()
        settingsItems.after {
            val row = newInstance(
                categoryRow.owner, categoryRow.proto,
                int(iconId), int(0), nullObject, string("s_reseam"), string(TITLE),
            )
            capture("items").callVirtual(Type.ArrayList, "add", "(Ljava/lang/Object;)Z", row)
        }
        categorySelected.before { whenEqual(param(1), int(ROW_POSITION)) { param(1).assign(int(ROW_POSITION + 1)) } }
        categoryClicked.before {
            whenEqual(param(1), int(ROW_POSITION)) {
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
