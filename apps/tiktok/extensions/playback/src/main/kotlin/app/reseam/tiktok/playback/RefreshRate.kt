// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("RefreshRate")

package app.reseam.tiktok.playback

import app.reseam.runtime.Export
import app.reseam.tiktok.settings.PlaybackSettings

/** The rate TikTok asks for, or 0 to leave it to the system while the setting is on. */
@Export
fun preferredRate(rate: Float): Float = if (PlaybackSettings.keepRefreshRate.value) 0f else rate
