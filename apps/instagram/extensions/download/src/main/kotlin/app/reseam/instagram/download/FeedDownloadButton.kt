// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedDownloadButton")

package app.reseam.instagram.download

import android.app.Application
import app.reseam.bundle.resumedActivity
import app.reseam.bundle.trackResumedActivity
import app.reseam.instagram.callbacks.LithoClick
import app.reseam.runtime.Export

@Export fun trackActivity(app: Application) = trackResumedActivity(app)

@Export fun click(post: Any): Any = LithoClick { download(postMedia(post), resumedActivity(), shownSlide(post)) }

@Export external fun create(save: Any, post: Any): Any

@Export external fun postMedia(post: Any): Any?

@Export external fun shownSlide(post: Any): Int
