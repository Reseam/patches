// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object MetaAiSettings : SettingsGroup(FacebookStrings) {
    val hideInFeed by toggle(default = true, icon = Vector.lucide("bot-off"))
    val hideQuestions by toggle(default = true, icon = Vector.lucide("badge-question-mark"))
    val hideInSearch by toggle(default = true, icon = Vector.lucide("search-x"))
    val hideCommentSummaries by toggle(default = false, icon = Vector.lucide("message-square-off"))
    val hideInComments by toggle(default = true, icon = Vector.lucide("bot-off"))
}
