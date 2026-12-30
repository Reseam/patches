// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import app.reseam.bundle.readAtomically
import app.reseam.bundle.writeAtomically
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule
import java.io.IOException

internal const val THEMES_MODULE_NAME = "ReseamDiscordThemes"

@ReactModule(name = THEMES_MODULE_NAME)
class ThemesModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    override fun getName(): String = THEMES_MODULE_NAME

    @ReactMethod(isBlockingSynchronousMethod = true)
    @Throws(IOException::class)
    fun readThemes(): String = reactApplicationContext.themeFile("themes.json").readAtomically()

    // Synchronous, since each change to the library first reads the one before it.
    @ReactMethod(isBlockingSynchronousMethod = true)
    @Throws(IOException::class)
    fun writeThemes(json: String): Boolean {
        reactApplicationContext.themeFile("themes.json").writeAtomically(json)
        return true
    }

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun reseamTheme(): String = RESEAM_THEME

    // An empty document means Discord's own theme.
    @ReactMethod
    @Throws(IOException::class)
    fun writeApplied(document: String) = writeApplied(reactApplicationContext, document.ifEmpty { null })

    @ReactMethod
    @Throws(IOException::class)
    fun share(fileName: String, json: String, title: String?) {
        val activity = getCurrentActivity() ?: return
        activity.shareThemeFile(fileName, json, title)
    }
}
