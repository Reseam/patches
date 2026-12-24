// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.favorites

import android.content.Context
import android.util.Base64
import app.reseam.bundle.jsonObject
import app.reseam.bundle.readAtomically
import app.reseam.bundle.strings
import app.reseam.bundle.writeAtomically
import app.reseam.discord.protobuf.ProtoField
import app.reseam.discord.protobuf.messageField
import app.reseam.discord.protobuf.protoFields
import app.reseam.discord.protobuf.settingsFields
import app.reseam.discord.protobuf.toSettings
import app.reseam.discord.protobuf.varintField
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

// Discord's settings hold the favorites in Favorites, a map from each channel or category to its place in the
// list, beside a few switches.
private const val FAVORITES = 15
private const val CHANNELS = 1
private const val SHOWN = 3
private const val KEY = 1

/**
 * An account's favorite channels, those Discord has and those only this phone has. Both clients keep one list,
 * so what Discord sends gets the phone's favorites added, and what they save leaves without them. Settings are
 * Discord's, a protobuf in base64.
 *
 * Made after wispy's Local Favorites plugin for Sunbird.
 */
class LocalFavorites private constructor(private val file: File) {
    private val stored = file.readAtomically().takeIf(String::isNotEmpty)?.let(::JSONObject)

    // Not saved: Discord's favorites can change while this patch isn't installed, and one of them taken for this phone's
    // would be removed from Discord.
    private var onDiscord: Set<String>? = null
    private var onPhone: Map<String, String> = stored?.getJSONObject("phone")?.let { phone -> phone.keys().asSequence().associateWith(phone::getString) }.orEmpty()
    private val shown = Client.entries.associateWithTo(mutableMapOf()) { client ->
        stored?.getJSONObject("shown")?.getJSONArray(client.name)?.strings()?.toSet().orEmpty()
    }

    /** Whether what Discord has was ever seen, without which a new favorite can't be told from one of Discord's. */
    @get:Synchronized
    val known get() = onDiscord != null

    /** The [settings] Discord sent, with this phone's favorites. A [partial] change without favorites has nothing to add to. */
    @Synchronized
    fun received(client: Client, settings: String, partial: Boolean): String {
        val fields = settingsFields(settings)
        if (partial && fields.none { it.number == FAVORITES }) return settings
        val favorites = fields.favorites()
        update(favorites)
        shown[client] = onPhone.keys
        save()
        if (onPhone.isEmpty()) return settings
        val switch = listOfNotNull(SWITCHED_ON.takeIf { favorites.none { it.number == SHOWN } })
        return fields.withFavorites(favorites + onPhone.values.map(::channel) + switch).toSettings()
    }

    /** Learns what Discord has from [settings] no client gets to see. */
    @Synchronized
    fun learn(settings: String) {
        update(settingsFields(settings).favorites())
        save()
    }

    /** Takes over the favorites in [settings] a client changed. One it never showed isn't gone when it is missing. */
    @Synchronized
    fun edited(client: Client, settings: String) {
        val discord = onDiscord ?: return
        val fields = settingsFields(settings)
        if (fields.none { it.number == FAVORITES }) return
        val channels = fields.favorites().channels()
        val removed = shown.getValue(client) - channels.keys
        onDiscord = discord intersect channels.keys
        onPhone = onPhone - removed + (channels - discord)
        shown[client] = onPhone.keys intersect channels.keys
        save()
    }

    /**
     * What Discord gets of the [settings] a client saves: all but this phone's favorites, and but the switch that shows
     * the list while Discord has none to show, or other devices would show an empty one.
     */
    @Synchronized
    fun saved(client: Client, settings: String): String {
        edited(client, settings)
        val fields = settingsFields(settings)
        val favorites = fields.favorites()
        val withoutPhone = favorites.filterNot { it.number == CHANNELS && it.key in onPhone }
        val synced = if (withoutPhone.any { it.number == CHANNELS }) withoutPhone else withoutPhone.filterNot { it.number == SHOWN && it.value.isNotEmpty() }
        return if (synced.size == favorites.size) settings else fields.withFavorites(synced).toSettings()
    }

    private fun update(favorites: List<ProtoField>) {
        val channels = favorites.channels().keys
        onDiscord = channels
        onPhone = onPhone - channels
    }

    private fun save() = file.writeAtomically(
        jsonObject(
            "phone" to JSONObject(onPhone),
            "shown" to JSONObject(shown.entries.associate { (client, keys) -> client.name to JSONArray(keys) }),
        ).toString(),
    )

    enum class Client { REACT_NATIVE, PHOENIX }

    companion object {
        private val accounts = HashMap<String, LocalFavorites>()

        @Synchronized
        fun of(context: Context, user: String): LocalFavorites =
            accounts.getOrPut(user) { LocalFavorites(File(context.filesDir, "reseam-patches/discord-local-favorites/$user.json")) }
    }
}

// A wrapped boolean, which is empty when the list is hidden.
private val SWITCHED_ON = messageField(SHOWN, listOf(varintField(1, 1)))

private fun List<ProtoField>.favorites() = filter { it.number == FAVORITES }.flatMap { protoFields(it.value) }

private fun List<ProtoField>.withFavorites(favorites: List<ProtoField>) = filterNot { it.number == FAVORITES } + messageField(FAVORITES, favorites)

private fun List<ProtoField>.channels() = filter { it.number == CHANNELS }.associate { it.key to Base64.encodeToString(it.value, Base64.NO_WRAP) }

private fun channel(entry: String) = messageField(CHANNELS, protoFields(Base64.decode(entry, Base64.DEFAULT)))

private val ProtoField.key get() = Base64.encodeToString(protoFields(value).first { it.number == KEY }.value, Base64.NO_WRAP)
