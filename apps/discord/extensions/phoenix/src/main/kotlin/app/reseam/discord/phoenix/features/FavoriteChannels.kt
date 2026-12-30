// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.util.Log
import app.reseam.discord.favorites.LocalFavorites
import app.reseam.discord.favorites.LocalFavorites.Client.PHOENIX
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.Ready
import app.reseam.discord.phoenix.rest.GetUserSettingsProto
import app.reseam.discord.phoenix.rest.ModifyUserSettingsProto
import app.reseam.discord.phoenix.rest.Rest

// Favorite channels added here stay on this phone: they are added to the settings Discord sends and taken out of
// those Phoenix saves.
internal object FavoriteChannels {
    @Volatile private var favorites: LocalFavorites? = null

    init {
        Gateway.edit(Ready) { ready ->
            val account = LocalFavorites.of(application, ready.user.id).also { favorites = it }
            // Discord leaves the settings out while Phoenix has them saved.
            if (ready.json.has("user_settings_proto")) ready.userSettingsProto = withLocal(ready.userSettingsProto)
            else if (!account.known) learn(account)
        }
        Gateway.edit(UserSettingsProtoUpdate) { if (it.type == PRELOADED_SETTINGS) it.proto = withLocal(it.proto, it.partial) }
        Rest.onResponse(GetUserSettingsProto) { request, response ->
            if (request.userSettingsProtoType == PRELOADED_SETTINGS) response.body.settings = withLocal(response.body.settings)
        }
        Rest.onResponse(ModifyUserSettingsProto) { request, response ->
            if (request.userSettingsProtoType == PRELOADED_SETTINGS) response.body.settings = withLocal(response.body.settings)
        }
        Rest.edit(ModifyUserSettingsProto) { change ->
            if (change.userSettingsProtoType == PRELOADED_SETTINGS) favorites?.let { change.body.settings = it.saved(PHOENIX, change.body.settings) }
        }
    }

    private fun withLocal(settings: String, partial: Boolean = false) = favorites?.received(PHOENIX, settings, partial) ?: settings

    private fun learn(account: LocalFavorites) = Rest.get(GetUserSettingsProto, PRELOADED_SETTINGS).whenComplete { response, error ->
        if (response != null) account.learn(response.body.settings)
        else Log.w("Reseam", "local favorites: cannot load Discord's favorites", error)
    }
}
