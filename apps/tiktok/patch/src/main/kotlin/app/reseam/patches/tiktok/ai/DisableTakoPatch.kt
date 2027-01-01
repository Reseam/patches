// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.ai

import app.reseam.patch.Type
import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.INBOX_ROWS
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.ai.bindings.InboxRows
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

// Ways a video's description opens, and the same ones without Tako's answer.
private val DESCRIPTION_PANELS_WITHOUT_TAKO = mapOf(1 to 0, 3 to 2)

val disableTako =
    patch(TikTokPatchStrings.disableTako) {
        description(TikTokPatchStrings.disableTakoDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionApp,
                InterfaceSettings.disableTako,
            ),
        )

        execute {
            gate(InterfaceSettings.disableTako) {
                takoEnabled.alwaysReturn(false)
                descriptionSections.all
                    .also { check(it.size == 2) { "Expected two Tako sections in descriptions, found ${it.size}" } }
                    .forEach { it.alwaysReturnNull() }
                showInboxRows.before { param(0).assign(InboxRows.withoutTako(param(0))) }
                descriptionPanelInit.after {
                    DESCRIPTION_PANELS_WITHOUT_TAKO.forEach { (withTako, plain) ->
                        whenEqual(staticField(descriptionPanel), int(withTako)) {
                            setStatic(descriptionPanel, int(plain))
                        }
                    }
                }
            }
        }
    }

private val takoEnabled =
    method("takoEnabled") {
        calls { owner("com.ss.android.ugc.aweme.tako.experiment.ITakoDisableDiffProtocol") }
        returns(Type.Boolean)
    }

private val descriptionSections =
    methods("descriptionSections") {
        calls { owner("com.ss.android.ugc.aweme.search.df.api.title.ITitlePanelSmartSearchService") }
    }

private val showInboxRows =
    method("showInboxRows") {
        inClass(klass(INBOX_ROWS))
        params(Type.List)
        strings("bulletin_join_inline_enable")
    }

private val descriptionPanelInit =
    method("descriptionPanelInit") {
        name("<clinit>")
        strings("feed_title_panel_style")
    }

private val descriptionPanel = descriptionPanelInit.field("descriptionPanel") { type(Type.Int) }
