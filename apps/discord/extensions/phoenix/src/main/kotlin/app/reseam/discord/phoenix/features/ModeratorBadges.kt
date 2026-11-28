// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.Permissions
import app.reseam.discord.phoenix.discord.BitwisePermissionFlags
import app.reseam.discord.phoenix.ui.Views

// A tag a member earns with any of [permissions].
private class StaffTag(val text: String, val color: Int, val permissions: List<BitwisePermissionFlags>)

private val OWNER_TAG = StaffTag("OWNER", 0xF0B232, emptyList())

private val STAFF_TAGS = with(BitwisePermissionFlags) {
    listOf(
        StaffTag("ADMIN", 0xE5484D, listOf(ADMINISTRATOR)),
        StaffTag("MANAGER", 0x2FA36B, listOf(MANAGE_GUILD, MANAGE_ROLES, MANAGE_CHANNELS)),
        StaffTag("MOD", 0x5865F2, listOf(MANAGE_MESSAGES, KICK_MEMBERS, BAN_MEMBERS, MODERATE_MEMBERS)),
    )
}

// After an author's name in chat, the staff tag their permissions in the open server earn, as a badge like Discord's own.
internal object ModeratorBadges {
    private class Author(val id: String, val person: Boolean)

    private val authors = MessageData { Author(it.author.id, person = it.author.bot != true && it.webhookId == null) }

    init {
        OpenServer.follow()
        Views.append(MessageHeader) { header, message -> staffTag(message)?.let { header.badge(it.text, it.color) } }
    }

    private fun staffTag(message: String): StaffTag? {
        val author = authors[message]?.takeIf { it.person } ?: return null
        val (guild, member) = GuildData.inOpenServer(author.id) ?: return null
        if (author.id == guild.ownerId) return OWNER_TAG
        val held = Permissions.of(guild, member)
        return STAFF_TAGS.firstOrNull { tag -> tag.permissions.any { it in held } }
    }
}
