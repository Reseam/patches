// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.whenEnabled

private class PluginOverride(val implementation: String, val setting: ToggleSetting, val enabled: Boolean)

private val overrides = RunList<PluginOverride>()

/** Turns off the plugin [implementation] (its class name, kept by Redex) while [setting] is on. Requires [pluginOverrides]. */
fun PatchRuntime.disablePlugin(implementation: String, setting: ToggleSetting) = overrides.add(PluginOverride(implementation, setting, false))

/**
 * Turns on the plugin [implementation] while [setting] is on. Requires [pluginOverrides]. Forcing the plugin's check
 * instead skips the check's own construction of the plugin, which its users then read as null.
 */
fun PatchRuntime.enablePlugin(implementation: String, setting: ToggleSetting) = overrides.add(PluginOverride(implementation, setting, true))

val pluginOverrides = patch {
    compatibleWith(MESSENGER)

    afterDependents {
        pluginOverride.before {
            overrides.values.forEach { plugin ->
                whenTrue(string(plugin.implementation).callVirtual(Type.String, "equals", proto(Type.Boolean, Type.Object), param(0))) {
                    whenEnabled(plugin.setting) { returnValue(callStatic("java.lang.Boolean", "valueOf", proto("java.lang.Boolean", Type.Boolean), bool(plugin.enabled))) }
                }
            }
        }
    }
}

// Every plugin check asks this first, including the ones inlined into their callers; an answer replaces the check.
private val pluginOverride = method("pluginOverride") {
    strings("SpectraImplementationOverrider", "Spectra: blocking implementation not in allowlist: %s")
}
