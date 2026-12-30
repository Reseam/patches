// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object GrokSettings : SettingsGroup(XStrings, X_KEYS) {
    val hideGrokTab by toggle(default = true, icon = Vector.lucide("bot-off"))
    val hideGrokPostButton by toggle(default = true, icon = Vector.lucide("sparkles"))
    val keepViewCounts by toggle(default = true, icon = Vector.lucide("chart-no-axes-column"))
    val hideGrokDrawerEntry by toggle(default = true, icon = Vector.lucide("panel-left"))
    val hideGrokPrompts by toggle(default = true, icon = Vector.lucide("message-square-dashed"))
    val hideGrokImageTools by toggle(default = true, icon = Vector.lucide("image-off"))
    val hideGrokComposer by toggle(default = true, icon = Vector.lucide("pen-off"))
    val hideGrokTextSelection by toggle(default = true, icon = Vector.lucide("text-cursor"))
}
