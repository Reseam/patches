// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeatureSwitchOverrides")

package app.reseam.x.featureswitches

import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.parseOverrides
import app.reseam.runtime.ChoiceValue
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue
import app.reseam.x.settings.AdvancedSettings
import com.x.featureswitches.FeatureSwitchesRepository
import java.util.concurrent.ConcurrentHashMap

private val overrides = ConcurrentHashMap<String, () -> Any?>()
@Volatile private var userOverrides = emptyMap<String, Any>()
@Volatile private var lastRepository: FeatureSwitchesRepository? = null
@Volatile private var readingAppValues: Thread? = null

/** Forces the switch [key] to [value], written as in the user overrides, while the toggle is on. */
@Export
fun force(key: String, value: String, toggleKey: String, toggleDefault: Boolean) {
    val toggle = ToggleValue(ReseamPatches.NAME, toggleKey, toggleDefault)
    val forced = typed(value)
    override(key) { forced.takeIf { toggle.value } }
}

/** Forces the switch [key] to the choice's value, written as in the user overrides, unless its default is chosen. */
@Export
fun forceChoice(key: String, choiceKey: String, choiceDefault: String) {
    val choice = ChoiceValue(ReseamPatches.NAME, choiceKey, choiceDefault)
    override(key) { choice.value.takeIf { it != choiceDefault }?.let(::typed) }
}

/** Forces the switch [key] off while [condition] holds. */
fun disableWhile(key: String, condition: () -> Boolean) = override(key) { false.takeIf { condition() } }

private fun override(key: String, value: () -> Any?) {
    overrides.merge(key, value) { first, second -> { first() ?: second() } }
}

@Export
fun applyUserOverrides() {
    userOverrides = parseOverrides(AdvancedSettings.featureSwitchOverrides.value).mapValues { typed(it.value) }
}

/** Null keeps the app's own value. The user's overrides win over the ones patches set. */
@Export
fun lookup(repository: FeatureSwitchesRepository, key: String): Any? {
    // X keeps a repository per account, so the flag list reads the one X used last.
    lastRepository = repository
    if (readingAppValues === Thread.currentThread()) return null
    return userOverrides[key] ?: overrides[key]?.invoke()
}

/** The switches X's server sent, with X's own values. */
internal fun appValues(): Map<String, Any?> {
    val repository = lastRepository ?: return emptyMap()
    readingAppValues = Thread.currentThread()
    try {
        return repository.featureSwitches
    } finally {
        readingAppValues = null
    }
}

/** The value a patch forces [key] to right now, if any. */
internal fun forcedValue(key: String): Any? = overrides[key]?.invoke()

private fun typed(value: String): Any = when {
    value.equals("true", ignoreCase = true) -> true
    value.equals("false", ignoreCase = true) -> false
    value.startsWith('[') && value.endsWith(']') ->
        value.removeSurrounding("[", "]").split(',').map(String::trim).filter(String::isNotEmpty)
    value.length >= 2 && value.startsWith('"') && value.endsWith('"') -> value.removeSurrounding("\"")
    else -> value.toLongOrNull() ?: value.toDoubleOrNull() ?: value
}
