// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("HiddenChats")

package app.reseam.instagram.inbox

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.instagram.settings.PrivacySettings
import app.reseam.runtime.Export
import java.lang.ref.WeakReference

// Kept out of the settings, so an export doesn't name anyone's chats.
private lateinit var hidden: SharedPreferences
private var inbox = WeakReference<Any>(null)
private var menuChat: String? = null

@Volatile private var revealed = false

@Export
fun init(app: Application) {
    hidden = app.getSharedPreferences("reseam_hidden_chats", Application.MODE_PRIVATE)
    app.registerComponentCallbacks(
        object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                if (level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN && revealed) toggleReveal()
            }

            override fun onConfigurationChanged(configuration: Configuration) {}

            @Deprecated("Deprecated in Java") override fun onLowMemory() {}
        }
    )
}

@Export
fun setInbox(rows: Any) {
    inbox = WeakReference(rows)
}

@Export
fun withoutHidden(rows: List<Any>?, account: String): List<Any>? {
    if (revealed || rows == null) return rows
    if (concealsAll()) return rows.filter { chatId(it) == null }
    if (!PrivacySettings.hideChats.value) return rows
    val chats = chats(account)
    return rows.filterNot { chatId(it) in chats }
}

@Export fun concealsAll(): Boolean = PrivacySettings.hideAllChats.value && !revealed

internal val hidesChats: Boolean
    get() = PrivacySettings.hideAllChats.value || PrivacySettings.hideChats.value && hasHiddenChats

/** Ghost mode uses the inbox title without Hide chats, which then never sets [hidden]. */
private val hasHiddenChats: Boolean
    get() = ::hidden.isInitialized && hidden.all.isNotEmpty()

internal fun toggleReveal() {
    revealed = !revealed
    refresh()
}

private fun refresh() {
    inbox.get()?.let(::rebuild)
}

@Export
fun withHideAction(actions: List<Any>, action: Any, chat: String): List<Any> {
    menuChat = chat
    return actions + action
}

@Export
fun labelHideAction(labels: Array<String?>, actions: List<Any>, action: Any, account: String) {
    val index = actions.indexOf(action)
    if (index < 0) return
    labels[index] = if (hidesChat(menuChat, account)) InstagramStrings.showInChatList else InstagramStrings.hideFromChatList
}

@Export
fun hideActionIcon(context: Context, hide: Int, show: Int, account: String): Drawable? =
    context.getDrawable(if (hidesChat(menuChat, account)) show else hide)

@Export
fun toggle(chat: String, account: String) {
    val chats = if (hidesChat(chat, account)) chats(account) - chat else chats(account) + chat
    hidden.edit().putStringSet(account, chats.ifEmpty { null }).apply()
    refresh()
}

private fun hidesChat(chat: String?, account: String): Boolean = chat in chats(account)

private fun chats(account: String): Set<String> = hidden.getStringSet(account, null).orEmpty()

/** Null for rows that aren't chats. */
@Export external fun chatId(row: Any): String?

@Export external fun rebuild(inbox: Any)
