// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.Verbatim
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.toggle

private val lineChoices = listOf(Choice("default", FacebookStrings.linesDefault)) +
    listOf("1", "2", "3", "4", "5", "6", "8", "10", "15", "20").map { Choice(it, Verbatim(it)) }

object PostSettings : SettingsGroup(FacebookStrings) {
    val fullPostText by toggle(default = false, icon = Vector.lucide("text-align-start"))
    val fullComments by toggle(default = false, icon = Vector.lucide("message-square-text"))
    val postLines by choice(default = "default", choices = lineChoices, icon = Vector.lucide("text-wrap"))
    val commentLines by choice(default = "default", choices = lineChoices, icon = Vector.lucide("text-wrap"))
    val showDates by toggle(default = true, icon = Vector.lucide("calendar"))
    val hideSong by toggle(default = false, icon = Vector.lucide("audio-lines"))
    val boldTime by toggle(default = false, icon = Vector.lucide("type"))
}
