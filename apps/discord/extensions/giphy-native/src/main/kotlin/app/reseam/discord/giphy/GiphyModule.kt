// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.giphy

import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule
import java.util.concurrent.CompletableFuture
import org.json.JSONArray

internal const val GIPHY_MODULE_NAME = "ReseamGiphy"

@ReactModule(name = GIPHY_MODULE_NAME)
class GiphyModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    override fun getName(): String = GIPHY_MODULE_NAME

    @ReactMethod
    fun search(query: String, limit: Int, locale: String, promise: Promise) = Giphy.search(query, limit, locale).settle(promise)

    @ReactMethod
    fun trending(limit: Int, locale: String, promise: Promise) = Giphy.trending(limit, locale).settle(promise)

    private fun CompletableFuture<JSONArray>.settle(promise: Promise) {
        whenComplete { gifs, error -> if (error == null) promise.resolve(gifs.toString()) else promise.reject(error) }
    }
}
