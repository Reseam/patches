// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.point

// The Facebook logo at the top of Home, given its view id once, when the bar builds it.
val wordmarkLogo = method("wordmarkBuilder") { strings("WordmarkNavigationBar#addWordmarkViewToLayout") }
    .point { invokeVirtual { owner(Type.View); name("setId") } }
    .captureArgumentAs("logo", 0)
