// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CommentMedia")

package app.reseam.instagram.download

import app.reseam.runtime.Export

@Export external fun photo(comment: Any): Any?

@Export external fun gifUrl(comment: Any): String?

@Export external fun author(comment: Any): String?
