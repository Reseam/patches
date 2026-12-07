// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.enumConstant
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.interaction.bindings.Counts
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

val showExactCounts =
    patch(TikTokPatchStrings.showExactCounts) {
        description(TikTokPatchStrings.showExactCountsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Video,
                TikTokStrings.sectionOverlay,
                InterfaceSettings.showExactCounts,
            ),
        )

        execute {
            val formatters = compactCountFormatters.flatMap { it.all }
            check(formatters.size == 4) {
                "Expected four count formatters, found ${formatters.size}"
            }
            gate(InterfaceSettings.showExactCounts) {
                formatters.forEach { formatter ->
                    formatter.before {
                        returnValue(call(Counts.exact, paramOfType(Type.Long)))
                    }
                    log.info(
                        "Exact counts: ${formatter.descriptor} returns the exact count instead of a compact one."
                    )
                }
                numberFormatOptions.before {
                    whenEqual(
                        paramOfType(numberNotation.descriptor),
                        staticField(numberNotation.enumConstant("COMPACT")),
                    ) {
                        paramOfType(numberNotation.descriptor)
                            .assign(staticField(numberNotation.enumConstant("STANDARD")))
                    }
                }
                log.info(
                    "Exact counts: ${numberFormatOptions.descriptor} replaces compact notation with standard notation."
                )
            }
        }
    }
