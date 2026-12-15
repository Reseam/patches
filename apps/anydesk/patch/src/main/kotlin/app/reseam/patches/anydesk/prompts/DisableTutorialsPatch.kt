// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.prompts

import app.reseam.anydesk.settings.AnyDeskSettings
import app.reseam.anydesk.settings.AnyDeskStrings
import app.reseam.patch.ClassTarget
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.anydesk.AnyDeskPatchStrings
import app.reseam.patches.anydesk.core.ANYDESK
import app.reseam.patches.anydesk.core.anyDeskSettings
import app.reseam.patches.anydesk.core.configKey
import app.reseam.patches.anydesk.core.configValue
import app.reseam.patches.anydesk.core.mainFragment

private const val AUTOSTART_KEY = "KEY_UI_ENABLE_TUTORIAL_AUTOSTART"

val disableTutorials = patch(AnyDeskPatchStrings.disableTutorials) {
    description(AnyDeskPatchStrings.disableTutorialsDescription)
    compatibleWith(ANYDESK)
    settings(anyDeskSettings, section(AnyDeskStrings.sectionPrompts, AnyDeskSettings.disableTutorials))

    execute {
        gate(AnyDeskSettings.disableTutorials) {
            mainTutorialAutostart.after { capture("tutorialAutostart").assign(int(0)) }
            connectionTutorialAutostart.after { capture("tutorialAutostart").assign(int(0)) }
        }
    }
}

private val autostartKey = configKey(AUTOSTART_KEY)

/** Returns the autostart value that decides, with the [requestedKey] preference, whether [fragment] starts its tutorial. */
private fun tutorialAutostart(label: String, fragment: ClassTarget, requestedKey: String) = method(label) {
    inClass(fragment)
    strings(requestedKey)
}
    .configValue(autostartKey, Type.Int)
    .captureAs("tutorialAutostart", Type.Int)

private val mainTutorialAutostart = tutorialAutostart("mainTutorial", mainFragment, "tutorial_main_requested")
private val connectionTutorialAutostart = tutorialAutostart(
    "connectionTutorial",
    klass("com.anydesk.anydeskandroid.gui.fragment.ConnectionFragment"),
    "tutorial_conn_requested",
)
