// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Session")

package app.reseam.instagram.refs

import android.app.Activity
import app.reseam.runtime.Export

/** The session of the account an activity shows, or null when nobody is logged in. */
@Export external fun sessionOf(activity: Activity): Any?

@Export external fun accountId(session: Any?): String
