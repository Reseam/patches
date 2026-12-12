// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.reviews

import app.reseam.discord.settings.DiscordStrings
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule
import java.io.IOException
import java.util.concurrent.CompletableFuture

internal const val REVIEWS_MODULE_NAME = "ReseamReviews"

// The screen asks the JavaScript side to sign in, since only Discord's own OAuth action authorizes ReviewDB
// with the account: it waits in nextAuthorization and answers with authorized or authorizationFailed.
@ReactModule(name = REVIEWS_MODULE_NAME)
class ReviewsModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    @Volatile private var waiting: Promise? = null
    @Volatile private var pending: CompletableFuture<String>? = null

    override fun getName(): String = REVIEWS_MODULE_NAME

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun menuLabel(): String = DiscordStrings.reviewDbMenu

    @ReactMethod
    fun open(user: String, name: String, viewer: String) {
        val activity = getCurrentActivity() ?: return
        activity.runOnUiThread { ReviewsScreen(activity, ReviewedUser(user, name, viewer), ::authorize).show() }
    }

    @ReactMethod
    fun nextAuthorization(promise: Promise) {
        waiting = promise
    }

    @ReactMethod
    fun authorized(location: String) {
        pending?.complete(location)
    }

    @ReactMethod
    fun authorizationFailed(reason: String) {
        pending?.completeExceptionally(IOException(reason))
    }

    private fun authorize(): CompletableFuture<String> {
        val location = CompletableFuture<String>()
        val waiter = waiting
        if (waiter == null) {
            location.completeExceptionally(IOException("Discord is not ready to sign in"))
            return location
        }
        waiting = null
        pending = location
        waiter.resolve(
            Arguments.createMap().apply {
                putString("clientId", ReviewDb.CLIENT_ID)
                putString("scope", ReviewDb.SCOPE)
                putString("redirectUri", ReviewDb.REDIRECT_URI)
            },
        )
        return location
    }
}
