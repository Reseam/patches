// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ChatMedia")

package app.reseam.facebook.chat

import app.reseam.runtime.Export

private const val ORIGINAL_DIMENSION = 16384.0

@Export
fun originalDimension(): Double = ORIGINAL_DIMENSION
