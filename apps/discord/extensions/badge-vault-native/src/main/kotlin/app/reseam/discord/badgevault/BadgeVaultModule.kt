// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.badgevault

import app.reseam.bundle.jsonObject
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.module.annotations.ReactModule
import org.json.JSONArray

internal const val BADGE_VAULT_MODULE_NAME = "ReseamBadgeVault"

@ReactModule(name = BADGE_VAULT_MODULE_NAME)
class BadgeVaultModule(context: ReactApplicationContext) : ReactContextBaseJavaModule(context) {
    override fun getName(): String = BADGE_VAULT_MODULE_NAME

    @ReactMethod(isBlockingSynchronousMethod = true)
    fun badgesOf(user: String): String =
        JSONArray(BadgeVault.of(user).map { jsonObject("id" to it.id, "name" to it.name, "image" to it.image) }).toString()
}
