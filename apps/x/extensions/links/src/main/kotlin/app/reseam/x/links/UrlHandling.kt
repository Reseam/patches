// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("UrlHandling")

package app.reseam.x.links

import android.content.Intent
import app.reseam.runtime.Export
import app.reseam.x.settings.LinkSettings

val mirrorHosts = setOf("vxtwitter.com", "fixvx.com", "fxtwitter.com", "fixupx.com", "twittpr.com", "fixtweet.com", "girlcockx.com")

@Export
fun normalizeIntent(intent: Intent?) {
    if (!LinkSettings.customUrlHandling.value) return
    val uri = intent?.data ?: return
    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return
    if (host in mirrorHosts) intent.data = uri.buildUpon().authority("x.com").build()
}
