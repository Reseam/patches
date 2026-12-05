// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("AppAnimations")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.settings.AppearanceSettings

@Export
fun decision(original: Enum<*>): Enum<*> {
    val forced = AppearanceSettings.appAnimations.value.ifEmpty { return original }
    return original.declaringJavaClass.enumConstants.first { it.name == "ANIMATION_DECISION_$forced" }
}
