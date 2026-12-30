// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import android.net.Uri
import android.util.Log
import app.reseam.discord.phoenix.gateway.Gateway
import app.reseam.discord.phoenix.rest.GetUserSettingsProto
import app.reseam.discord.phoenix.rest.ModifyUserSettingsProto
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.protobuf.ProtoField
import app.reseam.discord.protobuf.messageField
import app.reseam.discord.protobuf.protoFields
import app.reseam.discord.protobuf.settingsFields
import app.reseam.discord.protobuf.stringField
import app.reseam.discord.protobuf.toSettings
import app.reseam.discord.protobuf.varint
import app.reseam.discord.protobuf.varintField
import java.util.concurrent.atomic.AtomicBoolean

// Discord's frecency settings hold the GIF favorites in FavoriteGIFs, a map from each favorite's URL to
// FavoriteGIF { format, src, width, height, order }.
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

private const val CDN = "https://cdn.discordapp.com"
private val ATTACHMENTS = setOf("attachments", "ephemeral-attachments")

internal class FavoriteGif(val url: String, val format: GifFormat, val width: Int, val height: Int) {
    // Discord files an attachment under its own address, while the viewer shows it from the media server and signed.
    val key = Uri.parse(url).run { if (pathSegments.firstOrNull() in ATTACHMENTS) CDN + encodedPath else url }
}

// FavoriteGIFs as Discord last sent it, loaded on first use and kept current by its settings updates.
// A partial update without it leaves it as it was.
internal object FavoriteGifs {
    @Volatile private var favoriteGifs: List<ProtoField>? = null
    private val loading = AtomicBoolean()

    init {
        Gateway.edit(UserSettingsProtoUpdate) { update ->
            if (update.type != FRECENCY_SETTINGS) return@edit
            val sent = settingsFields(update.proto).favoriteGifs()
            if (sent != null || !update.partial) show(sent.orEmpty())
        }
    }

    /** Whether [gif] is a favorite, or null until the favorites are in, which redraws. */
    fun contains(gif: FavoriteGif): Boolean? = favoriteGifs?.any { it.holds(gif) } ?: null.also { load() }

    fun toggle(gif: FavoriteGif) {
        val fields = favoriteGifs ?: return
        val changed = if (fields.any { it.holds(gif) }) fields.filterNot { it.holds(gif) } else fields + entry(gif, fields)
        val body = ModifyUserSettingsProto.Body().apply { settings = listOf(messageField(FAVORITE_GIFS, changed)).toSettings() }
        Rest.send(ModifyUserSettingsProto, body, FRECENCY_SETTINGS).whenComplete { response, error ->
            if (response == null) Log.w("Reseam", "favorite media: cannot save the favorites", error)
            else show(settingsFields(response.body.settings).favoriteGifs().orEmpty())
        }
    }

    private fun load() {
        if (!loading.compareAndSet(false, true)) return
        Rest.get(GetUserSettingsProto, FRECENCY_SETTINGS).whenComplete { response, error ->
            if (response != null) return@whenComplete show(settingsFields(response.body.settings).favoriteGifs().orEmpty())
            loading.set(false)
            Log.w("Reseam", "favorite media: cannot load the favorites", error)
        }
    }

    private fun show(fields: List<ProtoField>) {
        favoriteGifs = fields
        Views.refresh()
    }

    private fun List<ProtoField>.favoriteGifs() = lastOrNull { it.number == FAVORITE_GIFS }?.let { protoFields(it.value) }

    private fun ProtoField.holds(gif: FavoriteGif) = number == GIFS && key == gif.key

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
        return messageField(GIFS, listOf(stringField(KEY, gif.key), messageField(VALUE, favorite)))
    }
}
