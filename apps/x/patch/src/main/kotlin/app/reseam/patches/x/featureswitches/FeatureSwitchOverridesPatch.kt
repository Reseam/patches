// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.featureswitches

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.ChoiceSetting
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.section
import app.reseam.patch.settings.stored
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.featureswitches.bindings.FeatureSwitchList
import app.reseam.x.featureswitches.bindings.FeatureSwitchOverrides
import app.reseam.x.settings.AdvancedSettings
import app.reseam.x.settings.XStrings

val featureSwitchOverrides = patch {
    compatibleWith(X)

    execute {
        // Every typed getter funnels through this one lookup.
        featureSwitchValue.before {
            val override = FeatureSwitchOverrides.lookup(thisObject, param(0))
            whenNotNull(override) { returnValue(override) }
        }
    }
}

val userFeatureSwitches = patch(XPatchStrings.userFeatureSwitches) {
    description(XPatchStrings.userFeatureSwitchesDescription)
    compatibleWith(X)
    dependsOn(featureSwitchOverrides)
    settings(
        xSettings,
        section(XSettingsPages.Advanced, XStrings.sectionAdvanced, AdvancedSettings.featureSwitches),
        stored(AdvancedSettings.featureSwitchOverrides),
    )

    execute {
        files.write(FEATURE_SWITCH_CATALOG, featureSwitchCatalog().encodeToByteArray())
        appEntry { FeatureSwitchOverrides.applyUserOverrides() }
        onAction(AdvancedSettings.featureSwitches) { FeatureSwitchList.open(activity) }
    }
}

/** Forces the given feature switches off while [toggle] is on. Requires [featureSwitchOverrides]. */
fun PatchRuntime.disableFeatureSwitches(toggle: ToggleSetting, vararg keys: String) =
    forceFeatureSwitches(toggle, *keys.map { it to "false" }.toTypedArray())

/** Forces each feature switch to its value, written as in the user overrides, while [toggle] is on. Requires [featureSwitchOverrides]. */
fun PatchRuntime.forceFeatureSwitches(toggle: ToggleSetting, vararg values: Pair<String, String>) {
    values.forEach { (key, _) -> requireSwitch(key) }
    appEntry {
        for ((key, value) in values) FeatureSwitchOverrides.force(string(key), string(value), string(toggle.key), bool(toggle.default))
    }
}

/** Forces the feature switch [key] to [choice]'s value, written as in the user overrides, unless its default is chosen. Requires [featureSwitchOverrides]. */
fun PatchRuntime.forceFeatureSwitch(key: String, choice: ChoiceSetting) {
    requireSwitch(key)
    appEntry { FeatureSwitchOverrides.forceChoice(string(key), string(choice.key), string(choice.default)) }
}

// X drops and renames switches between releases, and forcing one that nothing reads does nothing.
private fun PatchRuntime.requireSwitch(key: String) =
    require(methods(key) { strings(key) }.all.isNotEmpty()) { "X has no feature switch $key" }

val featureSwitchValue = klass("com.x.featureswitches.FeatureSwitchesRepositoryImpl").method("getFeatureSwitchValue") {
    params(Type.String, Type.Boolean)
    returns(Type.Object)
}
