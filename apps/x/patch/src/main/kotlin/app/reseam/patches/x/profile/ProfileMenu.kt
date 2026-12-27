// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.Type
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method

/** The buttons and menu of the bar that replaces a profile's banner after scrolling. */
internal val profileMenuItems = klass("profileMenuItems") { strings("ProfileMenuItems(askGrokItem=") }

// The constructor with a defaults mask calls this one.
internal val profileMenuItemsInit = profileMenuItems.method("<init>") { custom { Type.Int !in parameterTypes } }
