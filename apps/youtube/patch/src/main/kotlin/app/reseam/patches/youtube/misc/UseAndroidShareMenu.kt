// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.misc

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.section
import app.reseam.patch.skipWhen
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.commandRouter
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.youtube.misc.bindings.ShareMenu
import app.reseam.youtube.settings.AdvancedSettings
import app.reseam.youtube.settings.YouTubeStrings

// The share button fetches a share panel; its response carries the command that opens YouTube's sheet.
private val sharePanelReceived = method("share panel received") { strings("OK", "OTHER_ERROR") }

// Before the panel arrives, the share button shows YouTube's share sheet, still loading, as an action sheet.
private val showActionSheet = method("show action sheet") { strings("ShowActionSheetCommand needs to provided.") }

private val actionSheets = classTarget("action sheets") {
    requireNotNull(bytecode.findClass(showActionSheet.owner)) { "The action sheet class is missing" }
}

// Dismisses the sheet with the given id, or the sheet shown when there is none.
private val dismissActionSheet = method("dismiss action sheet") {
    inClass(actionSheets)
    params(OPTIONAL)
    returns(Type.Void)
}

private const val OPTIONAL = "j\$.util.Optional"

val useAndroidShareMenu = patch(YouTubePatchStrings.useAndroidShareMenu) {
    description(YouTubePatchStrings.useAndroidShareMenuDescription)
    compatibleWith(YOUTUBE)
    dependsOn(commandRouter)
    settings(youTubeSettings, section(YouTubeSettingsPages.Advanced, YouTubeStrings.sectionLinks, AdvancedSettings.useAndroidShareMenu))

    execute {
        showActionSheet.after { ShareMenu.actionSheetShown(thisObject) }
        ShareMenu.dismissActionSheet.implement {
            param(0).cast(actionSheets.descriptor).call(dismissActionSheet, callStatic(OPTIONAL, "empty", proto(OPTIONAL)))
            returnVoid()
        }
        sharePanelReceived.point("open share sheet") {
            invokeInterface { paramCount(1); returns(Type.Void) }
        }.captureArgumentAs("sheet", 1)
            .skipWhen { call(ShareMenu.openAndroidShareMenu, protobufBytes(capture("sheet"))) }
    }
}
