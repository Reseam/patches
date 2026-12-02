// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("QueryVariables")

package app.reseam.facebook.graphql

import app.reseam.bundle.ReseamPatches
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import java.util.concurrent.ConcurrentHashMap

private class Forced(val setting: ToggleValue, val value: Boolean)

private val forced = ConcurrentHashMap<String, Forced>()

@Export
fun force(variable: String, value: Boolean, toggleKey: String, toggleDefault: Boolean) {
    forced[variable] = Forced(ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault), value)
}

@Export
fun bool(variable: String?, value: Boolean?): Boolean? {
    val rule = forced[variable ?: return value] ?: return value
    return if (rule.setting.value) rule.value else value
}
