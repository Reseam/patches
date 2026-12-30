// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("YouTab")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.navigation.BrowsePage
import app.reseam.youtube.settings.AppearanceSettings

private const val OLD_YOU_TAB = "20.26.46"

/** The version to ask for a page as: YouTube lays out the You tab by it. */
@Export
fun pageAppVersion(version: String, page: String?): String =
    if (page == BrowsePage.LIBRARY && AppearanceSettings.oldYouTab.value) minOf(version, OLD_YOU_TAB) else version
