// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("OfflineVideos")

package app.reseam.tiktok.download

import app.reseam.runtime.Export

// Sizes TikTok has names for but offers only in some of its experiments.
private val MORE = listOf(240, 480)

@Export fun withMore(choices: List<Int>): List<Int> = (choices + MORE).distinct()
