// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.privacy

import app.reseam.facebook.ghost.bindings.GhostMode
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.GhostSettings
import app.reseam.patch.Type
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.forwardedParams
import app.reseam.patches.facebook.core.signatureCheck

val ghostMode = patch(FacebookPatchStrings.ghostMode) {
    description(FacebookPatchStrings.ghostModeDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Privacy,
            FacebookStrings.sectionGhostMode,
            GhostSettings.hideTyping,
            GhostSettings.hideReadReceipts,
            GhostSettings.hideStorySeen,
            GhostSettings.hideScreenshotNotifications,
        ),
    )

    execute {
        GhostMode.schedule.implement {
            returnValue(call(markReadScheduler, *forwardedParams(markReadScheduler)))
        }
        markReadSchedule.redirectTo(GhostMode.scheduleMarkRead)

        gate(GhostSettings.hideTyping) {
            chatTyping.before { param(1).assign(bool(false)) }
            commentTypingStart.alwaysReturn()
        }
        gate(GhostSettings.hideStorySeen) {
            storySeenSender.alwaysReturn()
        }
        gate(GhostSettings.hideScreenshotNotifications) {
            screenshotObserved.alwaysReturn()
            screenCaptured.forEach { alwaysReturn() }
        }
    }
}

private val markReadSchedule = method("markThreadRead") { strings("markAsReadThreadWithThreadIdentifier") }
    .point { invokeStatic { returns(Type.Boolean) } }

private val markReadScheduler = markReadSchedule.callee("markReadScheduler")

// Facebook's chats run on the messaging mailbox, which reports what you do in a chat.
private val chatMailbox = klass("chatMailbox") { strings("loadSDKThreadInfoList") }

private val chatTyping = method("chatTyping") {
    inClass(chatMailbox)
    params(Type.String, Type.Boolean)
}

private val commentTypingStart = method("commentTypingStart") {
    name("sendStartTypingMutation")
    returns(Type.Void)
}

private val storySeenRequest = method("storySeenRequest") { strings("derived_story_buckets_ids_list") }

private val storySeenSender = method("storySeenSender") {
    inClass(klass(storySeenRequest.owner))
    returns(Type.Void)
    calls(storySeenRequest)
}

private val screenshotObserved = klass("com.facebook.screenshot.ScreenshotContentObserver").method("onChange")

private val screenCaptured = methods("screenCaptured") {
    name("onScreenCaptured")
    params()
}
