// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.nothingx.core

import app.reseam.patch.after
import app.reseam.patch.patch
import app.reseam.patch.settings.openSettings
import app.reseam.patches.nothingx.NothingXPatchStrings

private const val OPEN_SETTINGS = "app.reseam.action.OPEN_SETTINGS"
private const val INTENT = "android.content.Intent"

// Nothing X draws its screens with Flutter, which leaves no settings list to add a row to.
val settingsEntry = patch(NothingXPatchStrings.settingsEntry) {
    description(NothingXPatchStrings.settingsEntryDescription)
    compatibleWith(NOTHING_X)
    dependsOn(nothingXSettings)

    execute {
        resources.addString("reseam_settings", "Reseam Settings") ?: error("could not add the shortcut title")
        val icon = manifest.edit { findByTag("application").single()["android:icon"] } ?: error("Nothing X has no icon")
        resources.addFile("xml", "reseam_shortcuts", "res/xml/reseam_shortcuts.xml", shortcuts(icon).toByteArray())

        manifest.edit {
            val activity = findByAttribute("android:name", MAIN_ACTIVITY).single { it.tag == "activity" }
            activity.appendChild(
                createElement("meta-data").apply {
                    this["android:name"] = "android.app.shortcuts"
                    this["android:resource"] = "@xml/reseam_shortcuts"
                },
            )
        }

        mainActivityOnCreate.after {
            // A saved state means Android is recreating the activity, which keeps the intent it was opened with.
            whenNull(param(0)) {
                val action = thisObject.callVirtual("android.app.Activity", "getIntent", "()Landroid/content/Intent;")
                    .callVirtual(INTENT, "getAction", "()Ljava/lang/String;")
                whenTrue(string(OPEN_SETTINGS).callVirtual("java.lang.String", "equals", "(Ljava/lang/Object;)Z", action)) {
                    openSettings()
                }
            }
        }
    }
}

private fun shortcuts(icon: String) = """
    <shortcuts xmlns:android="http://schemas.android.com/apk/res/android">
        <shortcut
            android:shortcutId="reseam_settings"
            android:enabled="true"
            android:icon="$icon"
            android:shortcutShortLabel="@string/reseam_settings">
            <intent
                android:action="$OPEN_SETTINGS"
                android:targetPackage="$NOTHING_X_PACKAGE"
                android:targetClass="$MAIN_ACTIVITY" />
        </shortcut>
    </shortcuts>
""".trimIndent()
