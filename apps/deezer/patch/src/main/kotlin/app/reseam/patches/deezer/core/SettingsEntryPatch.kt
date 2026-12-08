// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.core

import app.reseam.deezer.settings.bindings.OpenReseamSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patches.deezer.DeezerPatchStrings

private const val TITLE = "Reseam Settings"

// The row's default-arguments mask, set for the three optional parameters after the icon.
private const val ROW_DEFAULTS = 0x70

val settingsEntry = patch(DeezerPatchStrings.settingsEntry) {
    description(DeezerPatchStrings.settingsEntryDescription)
    compatibleWith(DEEZER)
    dependsOn(deezerSettings)

    execute {
        val title = resources.addString("reseam_settings", TITLE)?.toInt() ?: error("could not add the row title")
        val row = helpRow.callee("settingsRow")
        val text = resourceText.callee("resourceText")
        val textType = navigationSetting.method("<init>").parameterTypes.last()

        helpRow.captureArgumentAs("icon", 3).captureArgumentAs("composer", 7).after {
            val label = newInstance(text.owner, text.proto, int(title), int(0), nullObject, nullObject)
            val titles = newInstance(
                titleSubtitle.descriptor, proto(Type.Void, textType, textType, textType, Type.Boolean),
                label, nullObject, nullObject, bool(true),
            )
            val item = newInstance(listItem.descriptor, proto(Type.Void, textType), label)
            val setting = newInstance(
                navigationSetting.descriptor, navigationSetting.method("<init>").proto, titles, item, nullObject,
            )
            call(
                row, setting, newInstance(OpenReseamSettings.descriptor), capture("modifier"), capture("icon"),
                nullObject, nullObject, bool(false), capture("composer"), int(0), int(ROW_DEFAULTS),
            )
        }
    }
}

private val navigationSetting = klass("navigationSetting") { strings("NavigationSettingData(titleSubtitleData=") }

private val titleSubtitle = klass("titleSubtitle") { strings("TempoTitleSubtitleData(title=") }

private val listItem = klass("listItem") { strings("TempoListItemData(contentDescription=") }

private val settingsPage = method("settingsPage") { strings("settings_account", "settings_help_legal") }

private val helpTag = settingsPage.point("helpTag") { string("settings_help_legal") }

private val helpRow = helpTag
    .next { invokeStatic { paramCount(2); hasParam(Type.String) } }
    .captureArgumentAs("modifier", 0)
    .next { invokeStatic { returns(Type.Void); paramCount(10) } }

private val resourceText = helpTag.previous { invokeDirect { name("<init>"); params(Type.Int, Type.Int, "java.lang.Integer", Type.List) } }
