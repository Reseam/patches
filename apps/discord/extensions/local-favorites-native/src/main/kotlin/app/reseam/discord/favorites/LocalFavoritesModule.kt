// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.favorites

import app.reseam.discord.favorites.LocalFavorites.Client.REACT_NATIVE
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule

internal const val LOCAL_FAVORITES_MODULE_NAME = "ReseamLocalFavorites"

@ReactModule(name = LOCAL_FAVORITES_MODULE_NAME)
class LocalFavoritesModule(private val context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    override fun getName(): String = LOCAL_FAVORITES_MODULE_NAME

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun isKnown(user: String): Boolean = LocalFavorites.of(context, user).known

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun received(user: String, settings: String): String = LocalFavorites.of(context, user).received(REACT_NATIVE, settings, partial = false)

    @ReactMethod
    fun learn(user: String, settings: String) = LocalFavorites.of(context, user).learn(settings)

    // Synchronous, so the save that follows already leaves out what this one adds.
    @ReactMethod(isBlockingSynchronousMethod = true)
    fun edited(user: String, settings: String): Boolean {
        LocalFavorites.of(context, user).edited(REACT_NATIVE, settings)
        return true
    }

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun saved(user: String, settings: String): String = LocalFavorites.of(context, user).saved(REACT_NATIVE, settings)
}
