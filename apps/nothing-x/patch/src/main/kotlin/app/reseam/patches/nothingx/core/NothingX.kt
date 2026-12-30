// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.nothingx.core

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.invoke
import app.reseam.patch.klass
import app.reseam.patch.method

const val NOTHING_X_PACKAGE = "com.nothing.smartcenter"

val NOTHING_X: CompatiblePackage = NOTHING_X_PACKAGE("3.10.7")

internal const val MAIN_ACTIVITY = "com.nothing.smartcenter.host.MainActivity"

internal val mainActivityOnCreate = klass(MAIN_ACTIVITY).method("onCreate")
