// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.baconreader

import app.reseam.patches.redditclient.answerRedgifsThroughOkHttp
import app.reseam.patches.redditclient.fixRedgifsFor

val fixRedgifs = fixRedgifsFor(BACONREADER) { answerRedgifsThroughOkHttp() }
