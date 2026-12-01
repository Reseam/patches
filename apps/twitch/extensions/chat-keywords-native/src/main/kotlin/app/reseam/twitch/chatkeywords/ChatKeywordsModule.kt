// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.twitch.chatkeywords

import app.reseam.runtime.Export
import app.reseam.twitch.settings.ChatSettings
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule

private const val CHAT_KEYWORDS_MODULE_NAME = "ReseamTwitchChatKeywords"

// Twitch's R8 build renames this annotation, so the app finds the module through getName. The build
// still reads it to declare the module for the JavaScript extension.
@ReactModule(name = CHAT_KEYWORDS_MODULE_NAME)
class ChatKeywordsModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    override fun getName(): String = CHAT_KEYWORDS_MODULE_NAME

    /** Returns the keywords the user blacklisted, one per line. */
    @ReactMethod(isBlockingSynchronousMethod = true)
    fun blacklistedKeywords(): String = ChatSettings.blacklistedKeywords.value

    companion object {
        @Export
        @JvmStatic
        fun withChatKeywordsModule(modules: List<NativeModule>?, context: ReactApplicationContext): List<NativeModule> =
            modules.orEmpty() + ChatKeywordsModule(context)
    }
}
