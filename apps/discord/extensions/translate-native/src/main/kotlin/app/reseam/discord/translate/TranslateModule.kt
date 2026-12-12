// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.translate

import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.WritableMap
import com.facebook.react.module.annotations.ReactModule

internal const val TRANSLATE_MODULE_NAME = "ReseamTranslate"

@ReactModule(name = TRANSLATE_MODULE_NAME)
class TranslateModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    private val translations = MessageTranslations.of(context)

    override fun getName(): String = TRANSLATE_MODULE_NAME

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun shown(channel: String, message: String, content: String): WritableMap? =
        translations.shown(channel, message, content)?.let { shown ->
            Arguments.createMap().apply {
                putString("label", shown.label)
                putString("text", shown.text)
                putBoolean("pending", shown.pending)
            }
        }

    @ReactMethod
    fun whenTranslated(message: String, promise: Promise) {
        val translation = translations.requested(message) ?: return promise.resolve(null)
        translation.whenComplete { _, _ -> promise.resolve(null) }
    }

    // The message row is left out for a message without text to translate.
    @ReactMethod(isBlockingSynchronousMethod = true)
    fun menuLabels(channel: String, message: String, content: String): WritableMap =
        Arguments.createMap().apply {
            putString("message", translations.messageLabel(channel, message, content))
            putString("chat", translations.chatLabel(channel))
        }

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun toggleMessage(channel: String, message: String): Boolean = translations.toggleMessage(channel, message)

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun toggleChat(channel: String): Boolean = translations.toggleChat(channel)
}
