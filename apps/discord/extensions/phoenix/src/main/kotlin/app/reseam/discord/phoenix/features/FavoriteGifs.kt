// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.util.Base64
import android.util.Log
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.gateway.GatewayEvent
import app.reseam.discord.phoenix.json.DiscordObject
import app.reseam.discord.phoenix.rest.GetUserSettingsProto
import app.reseam.discord.phoenix.rest.ModifyUserSettingsProto
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject

// Discord's frecency settings hold the GIF favorites in FavoriteGIFs, a map from each favorite's URL to
// FavoriteGIF { format, src, width, height, order }.
private const val FRECENCY_SETTINGS = 2
private const val FAVORITE_GIFS = 2
private const val GIFS = 1
private const val KEY = 1
private const val VALUE = 2
private const val FORMAT = 1
private const val SRC = 2
private const val WIDTH = 3
private const val HEIGHT = 4
private const val ORDER = 5

internal enum class GifFormat(val value: Long) { IMAGE(1), VIDEO(2) }

internal class FavoriteGif(val url: String, val format: GifFormat, val width: Int, val height: Int)

private class UserSettingsProto(override val json: JSONObject) : DiscordObject {
    private val settings get() = json.getJSONObject("settings")
    val type: Int get() = settings.getInt("type")
    val proto: String get() = settings.getString("proto")
    val partial: Boolean get() = json.optBoolean("partial")
}

private object UserSettingsProtoUpdate : GatewayEvent<UserSettingsProto>("USER_SETTINGS_PROTO_UPDATE", ::UserSettingsProto)

// FavoriteGIFs as Discord last sent it, loaded on first use and kept current by its settings updates.
// A partial update without it leaves it as it was.
internal object FavoriteGifs {
    @Volatile private var favoriteGifs: List<ProtoField>? = null
    private val loading = AtomicBoolean()

    init {
        Gateway.edit(UserSettingsProtoUpdate) { update ->
            if (update.type != FRECENCY_SETTINGS) return@edit
            val sent = decode(update.proto).favoriteGifs()
            if (sent != null || !update.partial) show(sent.orEmpty())
        }
    }

    /** Whether [url] is a favorite, or null until the favorites are in, which redraws. */
    fun contains(url: String): Boolean? = favoriteGifs?.let { fields -> fields.any { it.number == GIFS && it.key == url } } ?: null.also { load() }

    fun toggle(gif: FavoriteGif) {
        val fields = favoriteGifs ?: return
        val changed = if (fields.any { it.number == GIFS && it.key == gif.url }) fields.filterNot { it.number == GIFS && it.key == gif.url } else fields + entry(gif, fields)
        val body = ModifyUserSettingsProto.Body().apply { settings = encode(listOf(messageField(FAVORITE_GIFS, changed))) }
        Rest.send(ModifyUserSettingsProto, body, "$FRECENCY_SETTINGS").whenComplete { response, error ->
            if (response == null) Log.w("Reseam", "favorite media: cannot save the favorites", error)
            else show(decode(response.body.settings).favoriteGifs().orEmpty())
        }
    }

    private fun load() {
        if (!loading.compareAndSet(false, true)) return
        Rest.get(GetUserSettingsProto, "$FRECENCY_SETTINGS").whenComplete { response, error ->
            if (response != null) return@whenComplete show(decode(response.body.settings).favoriteGifs().orEmpty())
            loading.set(false)
            Log.w("Reseam", "favorite media: cannot load the favorites", error)
        }
    }

    private fun show(fields: List<ProtoField>) {
        favoriteGifs = fields
        Views.refresh()
    }

    private fun decode(settings: String) = protoFields(Base64.decode(settings, Base64.DEFAULT))

    private fun encode(settings: List<ProtoField>) = Base64.encodeToString(protoMessage(settings), Base64.NO_WRAP)

    private fun List<ProtoField>.favoriteGifs() = lastOrNull { it.number == FAVORITE_GIFS }?.let { protoFields(it.value) }

    private val ProtoField.key get() = protoFields(value).first { it.number == KEY }.value.decodeToString()

    private val ProtoField.order get() = protoFields(protoFields(value).first { it.number == VALUE }.value).lastOrNull { it.number == ORDER }?.varint ?: 0

    private fun entry(gif: FavoriteGif, fields: List<ProtoField>): ProtoField {
        val order = fields.filter { it.number == GIFS }.maxOfOrNull { it.order } ?: 0
        val favorite = listOf(
            varintField(FORMAT, gif.format.value),
            stringField(SRC, gif.url),
            varintField(WIDTH, gif.width.toLong()),
            varintField(HEIGHT, gif.height.toLong()),
            varintField(ORDER, order + 1),
        )
        return messageField(GIFS, listOf(stringField(KEY, gif.url), messageField(VALUE, favorite)))
    }
}
