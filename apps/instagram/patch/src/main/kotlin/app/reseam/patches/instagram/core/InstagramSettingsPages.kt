// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.core

import app.reseam.instagram.settings.InstagramStrings
import app.reseam.patch.settings.SettingsPage
import app.reseam.patch.settings.Vector

internal object InstagramSettingsPages {
    val Feed = SettingsPage("feed", InstagramStrings.sectionFeed, order = 0, icon = Vector.lucide("house"))
    val Playback = SettingsPage("playback", InstagramStrings.sectionPlayback, order = 10, icon = Vector.lucide("clapperboard"))
    val Stories = SettingsPage("stories", InstagramStrings.sectionStories, order = 20, icon = Vector.lucide("circle-dashed"))
    val Media = SettingsPage("media", InstagramStrings.sectionMedia, order = 30, icon = Vector.lucide("image"))
    val Social = SettingsPage("social", InstagramStrings.sectionSocial, order = 40, icon = Vector.lucide("users"))
    val GhostMode = SettingsPage("ghost_mode", InstagramStrings.sectionGhostMode, order = 50, icon = Vector.lucide("ghost"))
    val MetaAi = SettingsPage("meta_ai", InstagramStrings.sectionMetaAi, order = 60, icon = Vector.lucide("bot-off"))
    val Appearance = SettingsPage("appearance", InstagramStrings.sectionAppearance, order = 70, icon = Vector.lucide("palette"))
}
