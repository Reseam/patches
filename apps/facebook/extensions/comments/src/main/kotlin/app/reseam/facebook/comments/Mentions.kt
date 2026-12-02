// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Mentions")

package app.reseam.facebook.comments

import app.reseam.facebook.settings.WritingSettings
import app.reseam.runtime.Export

@Export
fun suggests(text: CharSequence?): Boolean = !WritingSettings.tagSuggestionsAfterAt.value || text?.contains('@') == true
