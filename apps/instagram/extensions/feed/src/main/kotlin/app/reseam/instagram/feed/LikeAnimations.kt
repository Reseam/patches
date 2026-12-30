// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LikeAnimations")

package app.reseam.instagram.feed

import app.reseam.instagram.settings.InteractionSettings
import app.reseam.runtime.Export

@Export fun isChosen(): Boolean = InteractionSettings.likeAnimation.value != InteractionSettings.likeAnimation.default

@Export
fun choose(designs: Array<out Enum<*>>, own: Enum<*>?): Enum<*>? =
    designs.firstOrNull { it.name == InteractionSettings.likeAnimation.value } ?: own
