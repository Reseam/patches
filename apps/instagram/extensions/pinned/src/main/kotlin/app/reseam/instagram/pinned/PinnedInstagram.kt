// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PinnedInstagram")

package app.reseam.instagram.pinned

import android.graphics.drawable.Drawable
import app.reseam.runtime.Export

@Export external fun emptyPicture(): Int

@Export external fun photo(url: String, size: Int, ring: Int): Drawable

@Export external fun addButton(rail: Any?, image: Drawable, size: Long, margin: Long, label: String, key: String, click: Any?)

@Export external fun sendReel(session: Any?, media: Any?, id: String, username: String, picture: String)
