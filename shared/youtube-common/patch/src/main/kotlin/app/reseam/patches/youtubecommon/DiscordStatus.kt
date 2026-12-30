// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.PatchRuntime
import app.reseam.patch.ReseamPatch
import app.reseam.patch.patch
import app.reseam.patch.settings.SettingsHost
import app.reseam.patch.settings.SettingsSection

/** [start] calls the app's extension that tells Discord what plays, and [hooks] are what that needs. */
fun discordStatusFor(
    app: CompatiblePackage,
    settings: SettingsHost,
    section: SettingsSection,
    vararg hooks: ReseamPatch,
    start: PatchRuntime.() -> Unit,
): ReseamPatch = patch(YouTubeCommonPatchStrings.discordStatus) {
    description(YouTubeCommonPatchStrings.discordStatusDescription)
    compatibleWith(app)
    dependsOn(playingVideo, *hooks)
    settings(settings, section)

    execute {
        manifest.edit {
            findByTag("queries").first().appendChild(createElement("package").apply { this["android:name"] = "com.discord" })
        }
        start()
    }
}
