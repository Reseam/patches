// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("StartPage")

package app.reseam.reddit.start

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import app.reseam.reddit.settings.RedditSettings
import app.reseam.runtime.Export

/** Opens the start page over Home when [main] was started from the launcher, not by a link or after a rotation. */
@Export
fun open(main: Activity, savedState: Bundle?) {
    val page = RedditSettings.startPage.value.trim().substringAfter("reddit.com/").trim('/')
    if (page.isEmpty() || savedState != null || main.intent.action != Intent.ACTION_MAIN) return
    val link = Uri.parse("https://www.reddit.com/").buildUpon().appendEncodedPath(page).build()
    main.startActivity(Intent(Intent.ACTION_VIEW, link).setPackage(main.packageName))
}
