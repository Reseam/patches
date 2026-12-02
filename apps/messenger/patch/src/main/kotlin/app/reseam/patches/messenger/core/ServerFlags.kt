// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.core

import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.whenEnabled

private class FlagOverride(val id: Long, val setting: ToggleSetting, val value: Boolean)

private class NumberOverride(val id: Long, val setting: ToggleSetting, val value: Long)

private val flagOverrides = RunList<FlagOverride>()

private val numberOverrides = RunList<NumberOverride>()

/** Answers Messenger's server-side boolean flag [id] with [value] while [setting] is on. Ids change with every release. Requires [serverFlags]. */
fun PatchRuntime.overrideFlag(id: Long, setting: ToggleSetting, value: Boolean) = flagOverrides.add(FlagOverride(id, setting, value))

/** The same for a number parameter, such as a limit. Requires [serverFlags]. */
fun PatchRuntime.overrideNumber(id: Long, setting: ToggleSetting, value: Long) = numberOverrides.add(NumberOverride(id, setting, value))

val serverFlags = patch {
    compatibleWith(MESSENGER)

    afterDependents {
        flagValue.after {
            flagOverrides.values.forEach { flag ->
                whenEqual(param(1), long(flag.id)) { whenEnabled(flag.setting) { returnValue(bool(flag.value)) } }
            }
        }
        numberValue.after {
            numberOverrides.values.forEach { number ->
                whenEqual(param(1), long(number.id)) { whenEnabled(number.setting) { returnValue(long(number.value)) } }
            }
        }
    }
}

// Every Java read of a boolean or long MobileConfig parameter ends here, after the overrides Meta's own tools set.
private fun parameterValue(label: String, type: String) = method(label) {
    returns(type)
    paramCount(3)
    param(1, Type.Long)
    param(2, type)
    accesses { owner("com.facebook.mobileconfig.factory.MobileConfigValueSource"); name("DEFAULT__MISMATCH_UNIT_TYPE") }
}

private val flagValue = parameterValue("flagValue", Type.Boolean)

private val numberValue = parameterValue("numberValue", Type.Long)
