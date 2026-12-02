// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.chat

import app.reseam.facebook.chat.bindings.ChatMedia
import app.reseam.facebook.settings.ChatSettings
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

private const val JPEG_FULL_QUALITY = 100

private val transcoder = klass("com.facebook.msys.mci.transcoder.DefaultMediaTranscoder")

val originalChatMedia = patch(FacebookPatchStrings.originalChatMedia) {
    description(FacebookPatchStrings.originalChatMediaDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Chats, FacebookStrings.sectionChats, ChatSettings.originalPhotos, ChatSettings.originalVideos))

    execute {
        gate(ChatSettings.originalPhotos) {
            transcoder.method("getImageTranscodeQuality").alwaysReturn(JPEG_FULL_QUALITY)
            listOf("transcodeImage", "transcodeImageAsync").forEach { name ->
                transcoder.method(name).before {
                    param(1).assign(ChatMedia.originalDimension())
                    param(2).assign(ChatMedia.originalDimension())
                }
            }
        }
        // Lifts the size and bitrate limits but keeps Facebook's byte cap, so the server still takes the file.
        gate(ChatSettings.originalVideos) {
            videoPassthroughCheck.before {
                param(4).assign(int(Int.MAX_VALUE))
                param(5).assign(int(Int.MAX_VALUE))
                param(6).assign(int(0))
            }
        }
    }
}

private val videoPassthroughCheck = method("videoPassthroughCheck") {
    inClass(transcoder)
    paramCount(10)
}

