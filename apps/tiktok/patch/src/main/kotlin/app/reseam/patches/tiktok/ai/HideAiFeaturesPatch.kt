// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.ai

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val REMIX_CONFIG = "com.ss.android.ugc.aweme.story.ai.remix.exp.StoryRemixConfig"

// AI self and the AI cast come in a plugin. TikTok treats a missing service as a missing plugin.
private val PLUGIN_SERVICES =
    listOf(
        "portrait.service.IAIPortraitFeatureService",
        "theater.service.IAITheaterFeatureService",
        "theater.service.AITheaterProfileEntryService",
        "theater.service.AITheaterProfileService",
    )

val hideAiFeatures =
    patch(TikTokPatchStrings.hideAiFeatures) {
        description(TikTokPatchStrings.hideAiFeaturesDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionApp,
                InterfaceSettings.hideAiFeatures,
            ),
        )

        execute {
            gate(InterfaceSettings.hideAiFeatures) {
                PLUGIN_SERVICES.forEach { pluginService(it).alwaysReturnNull() }
                // Remix is off in a new config.
                remixConfig.after { returnValue(newInstance(REMIX_CONFIG)) }
            }
        }
    }

private fun pluginService(service: String) =
    method("pluginService") {
        flags(AccessFlags.STATIC)
        params()
        returns("com.ss.android.ugc.aweme.$service")
    }

private val remixConfig =
    method("remixConfig") {
        flags(AccessFlags.STATIC)
        params()
        returns(REMIX_CONFIG)
    }
