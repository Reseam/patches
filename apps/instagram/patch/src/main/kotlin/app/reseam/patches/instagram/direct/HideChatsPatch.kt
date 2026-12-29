// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.direct

import app.reseam.instagram.inbox.bindings.HiddenChats
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.PrivacySettings
import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.instagram.InstagramPatchStrings
import app.reseam.patches.instagram.core.INSTAGRAM
import app.reseam.patches.instagram.core.InstagramSettingsPages
import app.reseam.patches.instagram.core.SHARE_TARGET
import app.reseam.patches.instagram.core.THREAD_KEY
import app.reseam.patches.instagram.core.USER_SESSION
import app.reseam.patches.instagram.core.instagramSettings
import app.reseam.patches.instagram.core.userId
import app.reseam.patches.instagram.internal.inboxSectionShown
import app.reseam.patches.instagram.internal.inboxTitle

val hideChats = patch(InstagramPatchStrings.hideChats) {
    description(InstagramPatchStrings.hideChatsDescription)
    compatibleWith(INSTAGRAM)
    dependsOn(inboxTitle)
    settings(
        instagramSettings,
        section(InstagramSettingsPages.GhostMode, InstagramStrings.sectionPrivacy, PrivacySettings.hideChats, PrivacySettings.hideAllChats),
    )

    execute {
        appEntry { HiddenChats.init(application) }
        HiddenChats.chatId.implement {
            whenInstanceOf(param(0), chatRow.descriptor) { returnValue(chatId(param(0).cast(chatRow.descriptor).fieldOfType(THREAD_KEY))) }
            returnNull()
        }
        HiddenChats.rebuild.implement {
            call(rebuildRows, param(0).cast(inboxRows.descriptor))
            returnVoid()
        }

        inboxRows.method("<init>").after { HiddenChats.setInbox(thisObject) }
        chatRows.after { returnValue(HiddenChats.withoutHidden(result, accountOf(thisObject))) }
        // An empty list would otherwise ask for one page after another.
        loadMore.before { whenTrue(HiddenChats.concealsAll()) { returnVoid() } }

        addHideToChatMenu()
    }
}

internal fun CodeScope.accountOf(owner: ValueRef): ValueRef = owner.fieldOfType(USER_SESSION).field(userId)

internal fun CodeScope.chatId(threadKey: ValueRef): ValueRef = threadKey.call(threadKeyId)

private val threadKeyId = method("threadKeyId") {
    inClass(klass(THREAD_KEY))
    strings("thread:", "recipients:")
    returns(Type.String)
}

private val inboxSections = method("inboxSections") { calls(inboxSectionShown) }

private val inboxRows get() = klass(inboxSections.owner)

private val requestSections = method("inboxReload") {
    inClass(inboxRows)
    params(inboxRows.descriptor)
    calls { owner("kotlin.jvm.functions.Function3"); name("invoke") }
}.point { invokeVirtual { params(Type.List); returns(Type.Void) } }.callee("requestSections")

private val rebuildRows = requestSections.point { invokeStatic { params(inboxRows.descriptor); returns(Type.Void) } }.callee("rebuildRows")

private val storedSections = requestSections.point { opcode(Opcode.IPUT_OBJECT) }.field("storedSections")

private val inboxState get() = klass(storedSections.owner)

private val chatResults = method("chatResults") {
    accesses { owner(inboxState.descriptor) }
    params(inboxState.descriptor)
    returns(Type.List)
    flags(AccessFlags.PRIVATE)
}

private val chatRow = klass("chatRow") {
    hasInstanceField(THREAD_KEY)
    hasInstanceField(SHARE_TARGET)
    custom { methods.any { it.name == "getKey" } }
}

private val chatRows = method("chatRows") { calls(chatResults); returns(Type.List) }

private val loadMore = method("loadMoreChats") { strings("LoadInbox.loadMore: mode=") }
