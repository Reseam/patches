// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShareMenu")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.core.Endpoints
import app.reseam.youtube.core.ProtoTree
import app.reseam.youtube.navigation.Commands
import app.reseam.youtube.settings.AdvancedSettings
import java.lang.ref.WeakReference

private var actionSheets = WeakReference<Any>(null)

@Export
fun actionSheetShown(controller: Any) {
    actionSheets = WeakReference(controller)
}

@Export external fun dismissActionSheet(controller: Any)

@Export
fun openAndroidShareMenu(sheet: ByteArray): Boolean {
    if (!AdvancedSettings.useAndroidShareMenu.value) return false
    if (ProtoTree.messageWith(sheet, Endpoints.SYSTEM_SHARE)?.let(Commands::route) != true) return false
    // The share button opened YouTube's sheet, still loading, before the panel arrived.
    actionSheets.get()?.let(::dismissActionSheet)
    return true
}
