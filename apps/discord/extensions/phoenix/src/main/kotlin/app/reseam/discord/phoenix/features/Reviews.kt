// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.bundle.resumedActivity
import app.reseam.discord.phoenix.WireValue
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.rest.CreateOauth2Authorization
import app.reseam.discord.phoenix.rest.GetUserProfile
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.text
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.reviews.ReviewDb
import app.reseam.discord.reviews.ReviewedUser
import app.reseam.discord.reviews.ReviewsScreen
import app.reseam.discord.settings.DiscordStrings

private const val REVIEWS = "reseam.reviewdb"
private const val ICON = "ic_mana_chat_dots"
private val NOTE = view { accessibilityId("Note"); within(view { accessibilityId("profile-tab-pages") }) }

// A row under the profile's Note opening the user's reviews. Signing in authorizes ReviewDB's Discord app
// over Discord's own connection, as its authorize screen does once the user accepts.
internal class Reviews {
    private class Profile(val id: String, val name: String)

    @Volatile private var shown: Profile? = null
    @Volatile private var me: String? = null

    init {
        Gateway.edit(Ready) { me = it.user.id }
        // Phoenix asks for a profile each time it opens one, so the latest is the one on screen.
        Rest.onResponse(GetUserProfile) { response -> response.body.user.let { shown = Profile(it.id, it.globalName ?: it.username) } }
        Views.clone(NOTE) {
            edit(NOTE) {
                accessibilityId = REVIEWS
                accessibilityLabel = DiscordStrings.reviewDbMenu
                set("accessibilityHint", WireValue.Null)
            }
            edit(TEXT) { text = DiscordStrings.reviewDbMenu }
            edit(IMAGE) { uri = iconUri(ICON) }
        }
        Views.on(view { accessibilityId(REVIEWS) }, "press") { _, _ ->
            val profile = shown ?: return@on false
            val viewer = me ?: return@on false
            val activity = resumedActivity() ?: return@on false
            activity.runOnUiThread { ReviewsScreen(activity, ReviewedUser(profile.id, profile.name, viewer), ::authorize).show() }
            false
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
