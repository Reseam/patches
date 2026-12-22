// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.bundle

import app.reseam.patch.PatchRuntime

const val SETTINGS_ICON = "reseam_settings_icon"

private const val LOGO = "reseam_logo"

val reseamLogo: ByteArray get() = resource("/brand/logo.png").readBytes()

fun PatchRuntime.addSettingsIcon(): Int =
    resources.addFile("drawable", SETTINGS_ICON, "res/drawable/$SETTINGS_ICON.xml", resource("/brand/$SETTINGS_ICON.xml").readBytes()).toInt()

fun PatchRuntime.reseamLogoId(): Int =
    (resources.id("drawable", LOGO) ?: resources.addFile("drawable", LOGO, "res/drawable/$LOGO.png", reseamLogo)).toInt()
