// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.featureswitches

import android.content.Context
import app.reseam.bundle.objects
import app.reseam.bundle.parseOverrides
import app.reseam.x.settings.AdvancedSettings
import org.json.JSONArray

private const val CATALOG = "reseam-patches/x-feature-switches.json"

internal enum class SwitchType { BOOLEAN, INT, LONG, FLOAT, DOUBLE, STRING, LIST }

/** A switch X reads, and its value without the user's override as override text, or null when only X knows it. */
internal class FeatureSwitch(val key: String, val type: SwitchType?, val appValue: String?) {
    /** Whether the switch is on or off with a known value, so a toggle can show it. */
    val isToggle get() = type == SwitchType.BOOLEAN && appValue != null
}

/** Every switch the patch found X reading, the server sent, or the user overrides, by key. */
internal fun loadSwitches(context: Context): List<FeatureSwitch> {
    val catalog =
        context.assets.open(CATALOG).bufferedReader().use { JSONArray(it.readText()) }.objects().associateBy { it.getString("key") }
    val app = appValues()
    return (catalog.keys + app.keys + savedOverrides().keys).toSortedSet().map { key ->
        val value = forcedValue(key) ?: app[key] ?: catalog[key]?.opt("default")
        val type =
            catalog[key]?.getString("type")?.let { SwitchType.valueOf(it.uppercase()) }
                ?: SwitchType.BOOLEAN.takeIf { value is Boolean }
        FeatureSwitch(key, type, value?.let { overrideText(it, type) })
    }
}

internal fun savedOverrides(): Map<String, String> = parseOverrides(AdvancedSettings.featureSwitchOverrides.value)

/** Saves [value] as the user's override for [key], or drops the override when [value] is null. */
internal fun saveOverride(key: String, value: String?) {
    val overrides = savedOverrides().toMutableMap()
    if (value == null) overrides.remove(key) else overrides[key] = value
    AdvancedSettings.featureSwitchOverrides.value = overrides.entries.joinToString("\n") { (key, value) -> "$key=$value" }
}

private fun overrideText(value: Any, type: SwitchType?): String =
    when {
        value is List<*> -> value.joinToString(", ", "[", "]")
        value is Number && (type == SwitchType.INT || type == SwitchType.LONG) -> value.toLong().toString()
        else -> value.toString()
    }
