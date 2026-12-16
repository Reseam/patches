// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.bundle.descendants
import app.reseam.discord.phoenix.discord.ProfileEffectCollectibleItem
import app.reseam.discord.phoenix.rest.GetCollectiblesProduct
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.uri
import org.json.JSONObject

// Discord serves every avatar decoration and nameplate in both forms.
private val ANIMATED = Regex("(/collectibles-shop/.+)/animated$")
private const val STILL = "$1/static"

internal object StillDecorations {
    init {
        Views.edit(IMAGE) { uri = uri?.replace(ANIMATED, STILL) }
        Rest.onResponse(GetCollectiblesProduct) { product ->
            (product.body as JSONObject).descendants().filter { it.has("reducedMotionSrc") }.map(::ProfileEffectCollectibleItem).forEach(::hold)
        }
    }

    // An effect plays its layers one after another, so this leaves one that stays, with Discord's image for reduced motion.
    private fun hold(effect: ProfileEffectCollectibleItem) {
        val layer = effect.effects.firstOrNull() ?: return
        layer.src = effect.reducedMotionSrc
        layer.randomizedSources = mutableListOf()
        layer.start = 0
        layer.loop = true
        layer.loopDelay = 0
        effect.effects = mutableListOf(layer)
    }
}
