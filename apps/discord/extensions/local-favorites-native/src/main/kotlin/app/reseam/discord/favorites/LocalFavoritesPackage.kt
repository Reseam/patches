// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.favorites

import app.reseam.runtime.Export
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.ReactApplicationContext

// Names no React Native type, which R8 renames; the patch adds the app's package interface.
object LocalFavoritesPackage {
    fun createNativeModules(context: ReactApplicationContext): List<NativeModule> = listOf(LocalFavoritesModule(context))

    fun createViewManagers(context: ReactApplicationContext): List<Any> = emptyList()

    @Export
    @JvmStatic
    fun addTo(packages: MutableList<Any?>) {
        if (packages.none { it === this }) packages.add(this)
    }
}
