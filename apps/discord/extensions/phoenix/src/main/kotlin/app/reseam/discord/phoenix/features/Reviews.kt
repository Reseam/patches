// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.bundle.resumedActivity
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.rest.CreateOauth2Authorization
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.reviews.ReviewDb
import app.reseam.discord.reviews.ReviewedUser
import app.reseam.discord.reviews.ReviewsScreen
import app.reseam.discord.settings.DiscordStrings

private const val REVIEWS = "reseam.reviewdb"
private const val ICON = "ic_mana_chat_dots"

// The message menu's ReviewDB row, opening the author's reviews. Signing in authorizes ReviewDB's Discord
// app over Discord's own connection, as its authorize screen does once the user accepts.
internal class Reviews {
    private class Author(val id: String, val name: String)

    private val authors = MessageData { Author(it.author.id, it.author.globalName ?: it.author.username) }
    @Volatile private var me: String? = null

    init {
        Gateway.edit(Ready) { me = it.user.id }
        MessageMenu.group { message -> authors[message]?.let { listOf(MenuRow(REVIEWS, DiscordStrings.reviewDbMenu, ICON)) } }
        MessageMenu.onPress(REVIEWS) { message ->
            val author = authors[message] ?: return@onPress
            val viewer = me ?: return@onPress
            val activity = resumedActivity() ?: return@onPress
            activity.runOnUiThread { ReviewsScreen(activity, ReviewedUser(author.id, author.name, viewer), ::authorize).show() }
        }
    }

    private fun authorize() =
        Rest.send(
            CreateOauth2Authorization,
            CreateOauth2Authorization.Body().apply {
                authorize = true
                permissions = "0"
            },
            query = mapOf("client_id" to ReviewDb.CLIENT_ID, "response_type" to "code", "redirect_uri" to ReviewDb.REDIRECT_URI, "scope" to ReviewDb.SCOPE),
        ).thenApply { it.body.location }
}
