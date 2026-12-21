// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.core

import android.net.Uri
import android.util.Base64

/** The text InnerTube carries a nested message as, in params and continuations. */
fun Proto.Writer.toUrlToken(): String =
    Uri.encode(Base64.encodeToString(toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP))

fun String.decodeUrlToken(): ByteArray = Base64.decode(Uri.decode(this), Base64.URL_SAFE)
