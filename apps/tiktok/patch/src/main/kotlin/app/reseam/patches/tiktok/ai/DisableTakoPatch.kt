// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.ai

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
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
                showInboxRows.before { param(0).assign(InboxRows.withoutTako(param(0))) }
            }
        }
    }

private val takoEnabled =
    method("takoEnabled") {
        calls { owner("com.ss.android.ugc.aweme.tako.experiment.ITakoDisableDiffProtocol") }
        returns(Type.Boolean)
    }

private val showInboxRows =
    method("showInboxRows") {
        inClass(klass(INBOX_ROWS))
        params(Type.List)
        strings("bulletin_join_inline_enable")
    }
