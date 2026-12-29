// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Reel")

package app.reseam.instagram.refs

import app.reseam.runtime.Export

/** The post of an item in a list of Reels, or null for cards between them. */
@Export external fun reelMedia(item: Any?): Any?

@Export external fun mediaType(media: Any?): Number?

/** When the post was published, in seconds. */
@Export external fun takenAt(media: Any?): Number?
