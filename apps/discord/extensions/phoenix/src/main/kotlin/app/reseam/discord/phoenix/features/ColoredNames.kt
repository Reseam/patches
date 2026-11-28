// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.discord.PartialUser
import app.reseam.discord.phoenix.roleColor
import app.reseam.discord.phoenix.ui.ViewProps
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.color
import app.reseam.discord.phoenix.ui.spans

// Phoenix wraps a mention's name in bidi isolates.
private val ISOLATES = charArrayOf('\u2068', '\u2069')

// Names in voice channels and mentions take the member's role color, as Phoenix gives authors and member lists.
internal object ColoredNames {
    private val mentions = MessageData { it.mentions }

    init {
        OpenServer.follow()
        Views.edit(VoiceUserName) { user -> colorOf(user)?.let { color = it } }
        Views.edit(MessageText) { message ->
            val users = mentions[message].orEmpty().ifEmpty { return@edit }
            spans = spans?.map { span -> span.apply { mentioned(users)?.let(::colorOf)?.let { color = it.toDouble() } } } ?: return@edit
        }
    }

    private fun ViewProps.Span.mentioned(users: List<PartialUser>): String? {
        val name = text?.trim(*ISOLATES)?.removePrefix("@") ?: return null
        return users.firstOrNull { displayName(it) == name }?.id
    }

    private fun colorOf(user: String) = GuildData.inOpenServer(user)?.let { (guild, member) -> guild.roleColor(member) }

    private fun displayName(user: PartialUser) = GuildData.inOpenServer(user.id)?.second?.nick ?: user.globalName ?: user.username
}
