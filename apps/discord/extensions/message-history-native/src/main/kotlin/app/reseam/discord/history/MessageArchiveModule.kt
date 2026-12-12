// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.history

import app.reseam.discord.settings.DiscordSettings
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.module.annotations.ReactModule
import org.json.JSONArray
import org.json.JSONObject

internal const val MESSAGE_ARCHIVE_MODULE_NAME = "ReseamMessageArchive"

@ReactModule(name = MESSAGE_ARCHIVE_MODULE_NAME)
class MessageArchiveModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    private val archive = MessageArchive.of(context)

    override fun getName(): String = MESSAGE_ARCHIVE_MODULE_NAME

    /**
     * The archive as JSON, as far as its features are on: `kept`, the kept messages oldest first, and
     * `edits`, each message's earlier versions oldest first.
     */
    @ReactMethod(isBlockingSynchronousMethod = true)
    fun load(): String = archive.snapshot().apply {
        if (!DiscordSettings.keepDeletedMessages.value) put("kept", JSONArray())
        if (!DiscordSettings.localEditHistory.value) put("edits", JSONObject())
    }.toString()

    @ReactMethod
    fun keep(message: String) = archive.keep(JSONObject(message))

    @ReactMethod
    fun setEdits(message: String, earlier: ReadableArray) = archive.setEdits(message, (0 until earlier.size()).map { earlier.getString(it)!! })

    @ReactMethod
    fun clear() = archive.clear()
}
