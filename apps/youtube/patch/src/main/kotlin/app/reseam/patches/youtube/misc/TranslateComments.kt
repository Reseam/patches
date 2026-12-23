// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.fieldOfType
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.entityPayload
import app.reseam.patches.youtubecommon.conversionContext
import app.reseam.patches.youtubecommon.conversionContextPath
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.misc.bindings.TranslateComments
import app.reseam.youtube.settings.CommentsSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val COMMAND = "com.google.protos.youtube.elements.CommandOuterClass\$Command"

val translateComments = patch(YouTubePatchStrings.translateComments) {
    description(YouTubePatchStrings.translateCommentsDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings)
    settings(youTubeSettings, section(YouTubeSettingsPages.Comments, YouTubeStrings.sectionComments, CommentsSettings.translateComments))

    execute {
        TranslateComments.tap.implement {
            // The handler itself is not public.
            val listener = tapHandler.classDef.info.interfaces.single()
            param(0).cast(listener).callInterface(listener, tapHandled.name, tapHandled.proto, nullObject, nullObject, nullObject)
            returnVoid()
        }
        gate(CommentsSettings.translateComments) {
            entityPayload.after { TranslateComments.commentLoaded(result) }
            tapHandler.method("<init>").after {
                val path = thisObject.field(tapHandler.fieldOfType(conversionContext.descriptor)).field(conversionContextPath)
                whenTrue(TranslateComments.isCommentButton(path)) {
                    val command = thisObject.field(tapHandler.fieldOfType(tapCommand.owner)).call(tapCommand)
                    TranslateComments.buttonCreated(thisObject, protobufBytes(command))
                }
            }
        }
    }
}

/** What a tap on a Litho button runs; it takes no view or touch when something else taps. */
private val tapHandled = method("Litho tap handled") {
    paramCount(3)
    param(0, Type.View)
    param(2, "android.view.MotionEvent")
    returns(Type.Void)
    calls { params(); returns(COMMAND) }
}

private val tapHandler = classTarget("Litho tap handler") {
    bytecode.findClass(tapHandled.owner) ?: error("The Litho tap handler class is missing")
}

private val tapCommand = tapHandled.point("tapped command") { invokeVirtual { params(); returns(COMMAND) } }.callee("tapped command")
