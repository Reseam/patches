// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.messenger.privacy

import app.reseam.messenger.privacy.bindings.LocalRead
import app.reseam.messenger.privacy.bindings.Presence
import app.reseam.messenger.privacy.bindings.Privacy
import app.reseam.messenger.settings.GhostSettings
import app.reseam.messenger.settings.MessengerStrings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.enumConstant
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.redirectTo
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.skipWhen
import app.reseam.patches.messenger.MessengerPatchStrings
import app.reseam.patches.messenger.core.MESSENGER
import app.reseam.patches.messenger.core.MessengerSettingsPages
import app.reseam.patches.messenger.core.THREAD_KEY
import app.reseam.patches.messenger.core.THREAD_SUMMARY
import app.reseam.patches.messenger.core.chatLaunch
import app.reseam.patches.messenger.core.launchedThread
import app.reseam.patches.messenger.core.messengerSettings
import app.reseam.patches.messenger.core.signatureCheck
import app.reseam.patches.messenger.core.threadSummaryModel

private const val AVAILABILITY_KEY = "make_user_available_when_in_foreground"

val ghostMode = patch(MessengerPatchStrings.ghostMode) {
    description(MessengerPatchStrings.ghostModeDescription)
    compatibleWith(MESSENGER)
    dependsOn(signatureCheck)
    settings(
        messengerSettings,
        section(
            MessengerSettingsPages.Privacy,
            MessengerStrings.sectionGhostMode,
            GhostSettings.hideReadReceipts,
            GhostSettings.markReadOnThisPhone,
            GhostSettings.keepMarkAsReadLocal,
            GhostSettings.hideDelivered,
            GhostSettings.hideTyping,
            GhostSettings.hideStoryViews,
            GhostSettings.appearOffline,
            GhostSettings.hideScreenshotNotifications,
        ),
    )

    execute {
        // Opening a chat schedules this job; Mark as read in the chat list goes another way and still works.
        gate(GhostSettings.hideReadReceipts) { seenOnOpen.alwaysReturn() }
        appEntry { Privacy.init(application) }
        chatLaunch.before { LocalRead.opened(param(3).field(launchedThread)) }
        isUnread.after {
            returnValue(LocalRead.unread(threadSummaryModel.member("key", param(0)), threadSummaryModel.member("newest", param(0)), result))
        }
        badgeCount.before { param(3).assign(LocalRead.badgeTotal(param(3))) }
        manualRead.captureArgumentAs("thread", 1).skipWhen { LocalRead.markedRead(capture("thread")) }
        manualUnread.captureArgumentAs("thread", 1).before { LocalRead.markedUnread(capture("thread")) }
        gate(GhostSettings.hideDelivered) { deliveryReceipts.alwaysReturn() }
        gate(GhostSettings.hideTyping) {
            // A stock client sends "not typing" too, so the server sees nothing unusual.
            mailboxTyping.before { param(1).assign(bool(false)) }
            mqttTyping.alwaysReturn()
        }
        gate(GhostSettings.hideStoryViews) {
            storySeenMailbox.alwaysReturn()
            storySeenGraphql.alwaysReturn()
        }
        gate(GhostSettings.appearOffline) {
            selfPresence.before { param(0).assign(bool(false)) }
            appStatePresence.before { param(0).assign(bool(false)) }
        }
        presenceWrite.before { param(2).assign(Presence.reportedStatus(param(2)).cast(presenceWrite.parameterTypes[2])) }
        availabilitySettings.forEach { redirectTo(Presence.putAvailability) }
        gate(GhostSettings.hideScreenshotNotifications) {
            screenshotObserver.alwaysReturn()
            screenCaptured.alwaysReturn()
        }
    }
}

// Every unread look of a row (bold text, count) asks this.
// The app icon and Chats tab badge total, counted from the database; parameter 3 is the total it logs.
private val badgeCount = method("badgeCount") { strings(" e2ee=") }

private val isUnread = method("unreadSnippet") {
    inClass(klass("com.facebook.messaging.threadlist.plugins.core.threadsnippet.unreadcount.UnreadCountSnippetImpl"))
    hasParam(THREAD_SUMMARY)
}.point { invokeStatic { params(THREAD_SUMMARY); returns(Type.Boolean) } }.callee("isUnread")

// Mark as read and Mark as unread from the menu of chats.
private val markThreads = method("markThreads") {
    strings("Mark thread as unread not supported for thread type: ")
}

private val manualRead = markThreads.point { invokeInterface { params(THREAD_KEY, "java.lang.Long", "kotlin.jvm.functions.Function1") } }

private val manualUnread = markThreads.point { invokeInterface { params(THREAD_KEY, "kotlin.jvm.functions.Function1") } }

private val seenOnOpen = method("seenOnOpen") { strings("mark_read_broadcast") }

private val deliveryReceipts = method("deliveryReceipts") { strings("send_delivery_receipt_batch") }

private val mailboxTyping = method("mailboxTyping") { strings("setTypingIndicatorForThreadWithThreadIdentifier") }

private val typingState = klass("typingState") { enumConstants("IDLE", "TYPING", "LLM_STREAMING") }

private val mqttTyping = method("mqttTyping") {
    strings("/t_st")
    accesses { owner(typingState.descriptor); name(typingState.enumConstant("TYPING").name) }
}

private val storySeenMailbox = method("storySeenMailbox") { strings("MontageMsysMarkReadHandler") }

private val storySeenGraphql = method("storySeenGraphql") { strings("MontageMarkSeenMutation") }

private val presenceManager = klass("presenceManager") { strings("DefaultPresenceManagerThread") }

// The presence manager's own (boolean) report of whether you are available.
private val selfPresence = method("selfPresence") {
    inClass(presenceManager)
    params(Type.Boolean)
    returns(Type.Void)
}

// What the manager reports instead when its own report is off, as the app comes to the front.
private val appStatePresence = presenceManager.method("onAppActive")
    .point { invokeVirtual { params(Type.Boolean); returns(Type.Void) } }
    .callee("appStatePresence")

private val presenceWrite = klass("com.facebook.presence.model.upi.PresenceWriteRequest").method("<init>") { paramCount(6) }

private val availabilitySettings = methods("availabilitySettings") { strings(AVAILABILITY_KEY) }.points {
    string(AVAILABILITY_KEY)
    then { invokeVirtual { owner("org.json.JSONObject"); name("put"); params(Type.String, Type.Boolean) } }
}

private val screenshotObserver = klass("com.facebook.screenshot.ScreenshotContentObserver").method("onChange")

private val screenCaptured = method("screenCaptured") {
    name("onScreenCaptured")
    params()
}
