// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.Proto
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.core.bytes
import app.reseam.youtube.core.number
import app.reseam.youtube.core.string

private const val COMMAND_ORIGIN = 2
private const val ORIGIN_PAGE = 11
private const val CHANNEL_ID_LENGTH = 24
private const val CHANNEL_LINK = "https://www.youtube.com/channel/"
private const val BADGE = 1147
private const val SHELF_BADGE = 6
private const val BADGE_LABEL = 1
private const val BADGE_STYLE = 3

/** A label on a card, told by its style because its words are translated. */
enum class Badge(internal val style: Long) {
    MEMBERS_ONLY(13),
    FEATURED(55),
}

object CardFacts {
    /** The browse id of the page the server sent the tree for. Search results and headers have none. */
    val originPage = TreeFact { tree ->
        ProtoTree.messages(tree).firstNotNullOfOrNull { message ->
            message.fields.bytes(Endpoints.COMMAND)?.let { ProtoTree.bytesAt(it, listOf(COMMAND_ORIGIN, ORIGIN_PAGE)) }
        }?.decodeToString()
    }

    /** The first channel the tree names or links to, which is the one that made the card. */
    val channelId = TreeFact { tree ->
        ProtoTree.messages(tree).flatMap { it.fields }.mapNotNull { it.bytes }.firstNotNullOfOrNull(::channelIn)
    }

    val badges = TreeFact { tree -> ProtoTree.messages(tree).flatMap { it.fields }.mapNotNull(::badgeIn).toSet() }

    private fun channelIn(value: ByteArray): String? {
        if (value.size != CHANNEL_ID_LENGTH && value.size != CHANNEL_LINK.length + CHANNEL_ID_LENGTH) return null
        return value.decodeToString().removePrefix(CHANNEL_LINK).takeIf { it.length == CHANNEL_ID_LENGTH && it.startsWith("UC") }
    }

    private fun badgeIn(field: Proto.Field): Badge? {
        if (field.number != BADGE && field.number != SHELF_BADGE) return null
        val badge = field.bytes?.let(Proto::fieldsOrNull)?.takeIf { it.string(BADGE_LABEL) != null } ?: return null
        return Badge.entries.firstOrNull { it.style == badge.number(BADGE_STYLE) }
    }
}
