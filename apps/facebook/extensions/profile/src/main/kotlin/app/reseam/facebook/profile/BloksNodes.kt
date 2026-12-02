// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BloksNodes")

package app.reseam.facebook.profile

import android.util.SparseArray
import app.reseam.facebook.settings.MenuSettings
import app.reseam.facebook.settings.ProfileSettings
import app.reseam.runtime.Export
import com.facebook.graphservice.interfaces.Tree
import java.util.WeakHashMap

private val PROFILE_ACTION = "profile_action".hashCode()
private val ENTITY = "entity".hashCode()
private val FRIENDSHIP = "friendship_status".hashCode()
private const val REMEMBERED_ACTIONS = 512

private val notes = listOf("com.bloks.www.bloks.profile.note.", "com.bloks.www.bloks.profile.async.fetch.note_bubble")
private val gifts = listOf("fb://gift/", "/gifts/start")
private val giftApp = Regex("com\\.bloks\\.www\\.[\\w.]*gift")
private const val CREATE_PAGE = "condensed_switcher_create_another_profile_key"
private val quoted = Regex("\"([^\"]+)\"")

// Server layouts name the GraphQL attribute behind each profile button; the attribute's tree says what the button does.
private val actions = object : LinkedHashMap<String, String>(REMEMBERED_ACTIONS, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>) = size > REMEMBERED_ACTIONS
}

// Layout passes, on several threads, read the same nodes again, so each node's verdict is kept.
private val verdicts = WeakHashMap<Any, Boolean>()

@Export external fun attributes(node: Any): SparseArray<*>?

@Export
fun rememberActions(attributes: Map<*, *>?) {
    attributes?.forEach { (name, tree) ->
        val action = (tree as? Tree)?.getTree(PROFILE_ACTION) ?: return@forEach
        val type = action.getString(ACTION_TYPE) ?: return@forEach
        val kind = if (type == "FRIEND") "FRIEND:" + (tree.getTree(ENTITY)?.getString(FRIENDSHIP) ?: "") else type
        synchronized(actions) { actions[name as String] = kind }
    }
}

private fun anyEnabled() = ProfileSettings.hideNotes.value || ProfileSettings.hideGift.value ||
    ProfileSettings.hideMessageButton.value || ProfileSettings.hideAddFriendButton.value ||
    ProfileSettings.hideFollowButton.value || MenuSettings.hideCreatePage.value

private fun hiddenAction(kind: String?) = when (kind) {
    "MESSAGE", "MESSAGE_PAGE" -> ProfileSettings.hideMessageButton.value
    "FRIEND:CAN_REQUEST" -> ProfileSettings.hideAddFriendButton.value
    "FOLLOWING_STATUS" -> ProfileSettings.hideFollowButton.value
    else -> false
}

private fun hiddenText(text: String): Boolean =
    (ProfileSettings.hideNotes.value && notes.any { it in text }) ||
        (ProfileSettings.hideGift.value && (gifts.any { it in text } || giftApp.containsMatchIn(text))) ||
        (MenuSettings.hideCreatePage.value && CREATE_PAGE in text) ||
        hiddenAction(synchronized(actions) { actions[text] }) ||
        quoted.findAll(text).any { hiddenAction(synchronized(actions) { actions[it.groupValues[1]] }) }

private fun hides(node: Any): Boolean {
    synchronized(verdicts) { verdicts[node] }?.let { return it }
    val values = attributes(node)
    val hidden = values != null && (0 until values.size()).any { (values.valueAt(it) as? String)?.let(::hiddenText) == true }
    synchronized(verdicts) { verdicts[node] = hidden }
    return hidden
}

@Export
fun children(nodes: List<Any?>?): List<Any?>? {
    if (nodes.isNullOrEmpty() || !anyEnabled()) return nodes
    val kept = nodes.filterNot { it != null && hides(it) }
    return if (kept.size == nodes.size) nodes else kept
}
