// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.toggle

object StorySettings : SettingsGroup(FacebookStrings) {
    val disableAutoAdvance by toggle(default = false, icon = Vector.lucide("skip-forward"))
    val replayFinishedStory by toggle(default = false, icon = Vector.lucide("repeat"))
    val hideRingsOnPosts by toggle(default = false, icon = Vector.lucide("circle-dashed"))
    val hideRingsOnComments by toggle(default = false, icon = Vector.lucide("circle-dashed"))
    val uploadInHd by toggle(default = false, icon = Vector.lucide("upload"))
}
