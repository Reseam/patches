// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels

import app.reseam.instagram.settings.PlaybackSettings
import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.descriptor
import app.reseam.patch.enumConstant
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.INTEGER
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.labelledBoolean
import app.reseam.patches.instagram.core.reelsConfig
import app.reseam.patches.instagram.core.signatureCheck

private const val CHAT_DATA = "com.instagram.clips.intf.ClipsViewerDirectData"
private const val RECEIVED = 2

val chatReelsOnly = patch(InstagramPatchStrings.chatReelsOnly) {
    description(InstagramPatchStrings.chatReelsOnlyDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(signatureCheck)
    settings(instagramSettings, section(InstagramSettingsPages.Playback, PlaybackSettings.chatReelsOnly))

    execute {
        gate(PlaybackSettings.chatReelsOnly) {
            chatData.method("<init>").before { param(0).assign(receivedReels()) }
            reelsConfig.method("<init>").after {
                whenNotNull(thisObject.field(openedFromChat)) {
                    thisObject.set(chatPagesEnabled, bool(true))
                    thisObject.set(laterPagesDisabled, bool(true))
                }
            }
        }
    }
}

private val chatData = klass(CHAT_DATA)

private val openedFromChat = reelsConfig.fieldOfType(CHAT_DATA)

private val chatPagesEnabled = labelledBoolean(reelsConfig.method("toString"), ", enableClipsDualPagination=")

private val laterPagesDisabled = labelledBoolean(reelsConfig.method("toString"), ", shouldForceDisableTailLoads=")

private fun CodeScope.receivedReels() = when (val direction = chatData.method("<init>").parameterTypes.first()) {
    descriptor(INTEGER) -> callStatic(INTEGER, "valueOf", proto(INTEGER, Type.Int), int(RECEIVED))
    else -> staticField(klass(direction).enumConstant("RECEIVED"))
}
