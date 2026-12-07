// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.interaction.bindings.Shortcuts
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val removeAppShortcuts =
    patch(TikTokPatchStrings.removeAppShortcuts) {
        description(TikTokPatchStrings.removeAppShortcutsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionApp,
                InterfaceSettings.removeAppShortcuts,
            ),
        )

        execute {
            gate(InterfaceSettings.removeAppShortcuts) {
                publishAppShortcuts.alwaysReturn()
                log.info(
                    "App shortcuts: ${publishAppShortcuts.descriptor} returns early, so no shortcuts are published."
                )
                refreshAppShortcuts.alwaysReturn()
                log.info(
                    "App shortcuts: ${refreshAppShortcuts.descriptor} returns early, so shortcuts are never refreshed."
                )
            }
            // Shortcuts published before the setting was turned on stay until removed.
            appEntry {
                whenEnabled(InterfaceSettings.removeAppShortcuts) {
                    call(Shortcuts.removeAll, application)
                }
            }
        }
    }
