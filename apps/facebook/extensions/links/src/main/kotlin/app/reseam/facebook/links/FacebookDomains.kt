// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.links

import android.net.Uri
import java.util.Locale

private val facebookDomains = listOf("facebook.com", "fb.com", "fb.me", "fb.watch")

internal fun Uri.isFacebook(): Boolean {
    val host = host?.lowercase(Locale.ROOT) ?: return false
    return facebookDomains.any { host == it || host.endsWith(".$it") }
}
