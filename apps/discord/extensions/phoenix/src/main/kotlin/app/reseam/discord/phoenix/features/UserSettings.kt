// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.discord.phoenix.gateway.GatewayEvent
import app.reseam.discord.phoenix.json.DiscordObject
import org.json.JSONObject

// The types Discord gives its settings.
internal const val PRELOADED_SETTINGS = "1"
internal const val FRECENCY_SETTINGS = "2"

internal class UserSettingsProto(override val json: JSONObject) : DiscordObject {
    private val settings get() = json.getJSONObject("settings")
    val type: String get() = settings.getInt("type").toString()
    var proto: String
        get() = settings.getString("proto")
        set(value) { settings.put("proto", value) }
    val partial: Boolean get() = json.optBoolean("partial")
}

internal object UserSettingsProtoUpdate : GatewayEvent<UserSettingsProto>("USER_SETTINGS_PROTO_UPDATE", ::UserSettingsProto)
