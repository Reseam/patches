// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.inbox

import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method

private const val AWEME = "com.ss.android.ugc.aweme"

internal fun sectionEnabled(injector: String) = klass("$AWEME.$injector").method("enable")

// A chat row's right-side options. Without unread messages, showCameraIcon puts a camera there;
// the constructor and this setter are the only places that set it.
internal val chatCameraIconSetter = method("chatCameraIconSetter") { name("setShowCameraIcon") }

internal val chatCameraIconConstructor =
    method("chatCameraIconConstructor") {
        name("<init>")
        accesses { name("showCameraIcon") }
    }

internal val showChatCameraIcon = chatCameraIconConstructor.field { name("showCameraIcon") }

private val inboxRows = klass("$AWEME.inbox.widget.multi.MultiViewModel")

// The contacts permission card ("Chat with contacts") Inbox lists, or null when it is not shown.
internal val contactsCard =
    method("contactsCard") {
        inClass(inboxRows)
        accesses { name("CONTACTS") }
    }

// Posts Inbox's rows; it adds the follower guide ("New followers has moved") when one is set.
internal val postInboxRows =
    method("postInboxRows") {
        inClass(inboxRows)
        strings("postCombinedData before filter size = ")
    }

// Closing the follower guide clears it from its helper.
private val followerGuideClosed =
    method("followerGuideClosed") {
        inClass(inboxRows)
        strings("permanentOfflineGuide")
    }

private val followerGuideRow = klass("followerGuideRow") { strings("follower_guide") }

internal val followerGuide =
    followerGuideClosed.field("followerGuide") { type(followerGuideRow.descriptor) }

internal val followerGuideHelper =
    postInboxRows.field("followerGuideHelper") { type(followerGuide.owner) }
