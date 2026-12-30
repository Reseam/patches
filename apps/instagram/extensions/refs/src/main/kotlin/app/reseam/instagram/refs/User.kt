// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("User")

package app.reseam.instagram.refs

import app.reseam.runtime.Export

@Export external fun fromMedia(media: Any?): Any?

@Export external fun username(user: Any?): String?

@Export external fun userId(user: Any?): String?

@Export external fun fullName(user: Any?): String?

@Export external fun profilePicture(user: Any?): String?

@Export external fun cachedUser(session: Any?, id: String): Any?
