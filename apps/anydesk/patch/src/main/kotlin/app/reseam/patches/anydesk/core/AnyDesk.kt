// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.anydesk.core

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.invoke
import app.reseam.patch.klass

const val ANYDESK_PACKAGE = "com.anydesk.anydeskandroid"

val ANYDESK: CompatiblePackage = ANYDESK_PACKAGE("9.1.0")

val mainActivity = klass("com.anydesk.anydeskandroid.gui.activity.MainActivity")

val mainFragment = klass("com.anydesk.anydeskandroid.gui.fragment.MainFragment")
