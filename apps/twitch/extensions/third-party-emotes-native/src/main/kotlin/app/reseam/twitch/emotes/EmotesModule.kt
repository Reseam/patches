// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.twitch.emotes

import app.reseam.runtime.Export
import app.reseam.twitch.settings.TwitchStrings
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule
import org.json.JSONArray
import org.json.JSONObject

private const val EMOTES_MODULE_NAME = "ReseamTwitchEmotes"

// Twitch's R8 build renames this annotation, so the app finds the module through getName. The build
// still reads it to declare the module for the JavaScript extension.
@ReactModule(name = EMOTES_MODULE_NAME)
class EmotesModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    override fun getName(): String = EMOTES_MODULE_NAME

    /**
     * Returns a JSON array of the third-party emotes that chat shows in [channelId], global ones first and each
     * provider after those it overrides, or null while one of them has not answered yet. Each emote's `channelEmote`
     * says whether the emote comes from the channel's own set. The emote picker's sections and the emote card read it.
     */
    @ReactMethod(isBlockingSynchronousMethod = true)
    fun emotes(channelId: String): String? {
        val providers = Provider.entries.filter { it.enabled }
        val lists = listOf(GLOBAL, channelId).flatMap { channel -> providers.map { channel to reactApplicationContext.emotes(it, channel) } }
        if (lists.any { it.second == null }) return null
        val emotes = lists.flatMap { (channel, list) -> list.orEmpty().map { it.toJson().put("channelEmote", channel != GLOBAL) } }
        return JSONArray(emotes).toString()
    }

    /** Returns a JSON object of each provider's emote kinds and picker section titles, in the app's language. */
    @ReactMethod(isBlockingSynchronousMethod = true)
    fun labels(): String =
        JSONObject(
            Provider.entries.associate { provider ->
                val name = provider.displayName
                provider.key to JSONObject()
                    .put("channelEmote", TwitchStrings.emoteKindChannel(name))
                    .put("globalEmote", TwitchStrings.emoteKindGlobal(name))
                    .put("channelEmotes", TwitchStrings.emoteSectionChannel(name))
                    .put("globalEmotes", TwitchStrings.emoteSectionGlobal(name))
            },
        ).toString()

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun aliasOf(name: String): String = TwitchStrings.emoteAliasOf(name)

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun ownedBy(owner: String): String = TwitchStrings.emoteOwner(owner)

    companion object {
        @Export
        @JvmStatic
        fun withEmotesModule(modules: List<NativeModule>?, context: ReactApplicationContext): List<NativeModule> =
            modules.orEmpty() + EmotesModule(context)
    }
}
