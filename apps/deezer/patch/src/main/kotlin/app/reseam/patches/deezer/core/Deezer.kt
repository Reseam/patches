// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.core

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.classTarget
import app.reseam.patch.invoke
import app.reseam.patch.klass
import app.reseam.patch.method

const val DEEZER_PACKAGE = "deezer.android.app"

val DEEZER: CompatiblePackage = DEEZER_PACKAGE("9.0.28.3")

const val DEEZER_SIGNATURE = "5de8eb4098d2e35a2c3951a169bf9e19a680e2d4"

private val launcher = klass("com.deezer.android.ui.activity.LauncherActivity")

val launcherOnCreate = launcher.method("onCreate")

/** The activity every Deezer screen extends. */
val deezerActivity = classTarget("deezerActivity") { launcher.classDef.superclassChain.first() }
