// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.facebook.links

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import app.reseam.runtime.Export

/** The share target that opens a shared Facebook link in this app instead of the app it was shared from. */
@Export
class OpenInFacebook : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        facebookLink(intent)?.let { link ->
            try {
                startActivity(Intent(Intent.ACTION_VIEW, link).setPackage(packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: ActivityNotFoundException) {
            }
        }
        finish()
    }

    private fun facebookLink(intent: Intent): Uri? {
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: intent.dataString ?: return null
        val matcher = Patterns.WEB_URL.matcher(text)
        while (matcher.find()) {
            val link = Uri.parse(matcher.group().let { if (it.contains("://")) it else "https://$it" })
            if (link.isFacebook()) return link
        }
        return null
    }
}
