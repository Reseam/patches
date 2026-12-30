// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.messages

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.MessageSettings
import app.reseam.tiktok.settings.TikTokStrings

val hideNewGroupShare =
    patch(TikTokPatchStrings.hideNewGroupShare) {
        description(TikTokPatchStrings.hideNewGroupShareDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Inbox,
                TikTokStrings.sectionMessages,
                MessageSettings.hideNewGroupShare,
            ),
        )

        execute {
            gate(MessageSettings.hideNewGroupShare) {
                newGroupTarget.alwaysReturnNull()
                groupsAllowed.after { capture("allowed").assign(bool(false)) }
            }
        }
    }

private val newGroupKey =
    method("newGroupKey") {
        name("key")
        strings("im_create_group")
    }

private val newGroupTarget =
    method("newGroupTarget") {
        params("com.ss.android.ugc.aweme.sharer.model.SharePackage")
        calls {
            owner(newGroupKey.owner)
            name("<init>")
        }
    }

private val groupsAllowed =
    method("updateNewGroupButton") {
            inClass(klass("newGroupButton") { strings("CreateGroupChatWidget") })
            params()
            returns(Type.Void)
            opcode(Opcode.INSTANCE_OF)
        }
        .point { invokeStatic { returns(Type.Boolean) } }
        .next { resultOf(Type.Boolean) }
        .captureAs("allowed")
