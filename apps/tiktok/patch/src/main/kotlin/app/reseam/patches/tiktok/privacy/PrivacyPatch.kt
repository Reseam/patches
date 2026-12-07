// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.privacy

import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.PrivacySettings
import app.reseam.tiktok.settings.TikTokStrings

val privacy =
    patch(TikTokPatchStrings.privacy) {
        description(TikTokPatchStrings.privacyDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Privacy,
                TikTokStrings.sectionPrivacy,
                PrivacySettings.disableTelemetry,
                PrivacySettings.disableWatchHistory,
                PrivacySettings.hideTypingIndicator,
                PrivacySettings.disableSearchHistory,
            ),
        )

        execute {
            gate(PrivacySettings.disableTelemetry) {
                telemetry.all
                    .also { check(it.isNotEmpty()) { "No AppLog event calls" } }
                    .forEach { event ->
                        event.alwaysReturn()
                        log.info("Privacy: ${event.descriptor} sends no telemetry.")
                    }
            }
            gate(PrivacySettings.disableWatchHistory) {
                watchReports.all
                    .also {
                        check(it.size == 2) { "Expected two watch report calls, found ${it.size}" }
                    }
                    .forEach { report ->
                        report.alwaysReturn()
                        log.info("Privacy: ${report.descriptor} reports no watched videos.")
                    }
            }
            gate(PrivacySettings.hideTypingIndicator) {
                sendTyping.alwaysReturn()
                log.info("Privacy: ${sendTyping.descriptor} sends no typing status.")
            }
            gate(PrivacySettings.disableSearchHistory) {
                saveHistory.alwaysReturn()
                log.info("Privacy: ${saveHistory.descriptor} saves no search history.")

                if (bytecode.findClass(MANUAL_SEARCH_STORE) == null) {
                    log.info("Privacy: this release keeps no manual search store.")
                    return@gate
                }
                recordSearch.alwaysReturn()
                log.info("Privacy: ${recordSearch.descriptor} records no searches.")
            }
        }
    }
