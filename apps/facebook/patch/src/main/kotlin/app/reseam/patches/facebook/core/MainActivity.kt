// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method

// The main screen's own onCreate lives in its delegate, which holds the activity.
val mainActivityCreated = klass("com.facebook.katana.activity.FbMainTabActivityDelegate").method("onActivityCreate")

val mainActivityOfDelegate = mainActivityCreated.field("mainActivityOfDelegate") { name("activity") }
