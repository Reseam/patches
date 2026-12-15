// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.downloads

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.addNativeLibrary
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.musicActivityOnCreate
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.patches.youtubemusic.layout.bindMenuRow
import app.reseam.patches.youtubesavetodevice.saveNewDownloads
import app.reseam.patches.youtubesavetodevice.useOneTransferExecutor
import app.reseam.savetodevice.settings.SaveToDeviceSettings
import app.reseam.youtube.savetodevice.bindings.SaveToDevice
import app.reseam.youtubemusic.downloads.bindings.SaveToDeviceMenu
import app.reseam.youtubemusic.settings.YouTubeMusicStrings
import app.reseam.youtubesavetodevice.settings.SaveFormatSettings

val saveToDevice = patch(YouTubeMusicPatchStrings.saveToDevice) {
    description(YouTubeMusicPatchStrings.saveToDeviceDescription)
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(unlockDownloads)
    settings(
        youTubeMusicSettings,
        section(
            YouTubeMusicSettingsPages.Playback,
            YouTubeMusicStrings.sectionDownloads,
            SaveToDeviceSettings.saveFolder,
            SaveFormatSettings.saveAs,
            SaveToDeviceSettings.saveNewDownloads,
        ),
    )

    execute {
        saveNewDownloads()
        useOneTransferExecutor()
        addNativeLibrary("reseam_mp3")
        SaveToDeviceMenu.itemBytes.implement { returnValue(protobufBytes(param(0).cast(menuItem.descriptor))) }
        SaveToDeviceMenu.parseItem.implement { returnValue(parseProtobuf(menuItem, "menu item", param(0))) }
        menuItems.after { SaveToDeviceMenu.addItems(thisObject.fieldOfType(Type.Context), protobufBytes(param(0)), result) }
        trackControllerConstructor.after { SaveToDeviceMenu.setTrackController(thisObject) }
        SaveToDeviceMenu.removeTrack.implement {
            param(0).cast(removeTrack.owner).call(removeTrack, param(1), string(SINGLE_TRACKS))
            returnVoid()
        }
        playlistControllerConstructor.after { SaveToDeviceMenu.setPlaylistController(thisObject) }
        SaveToDeviceMenu.removePlaylist.implement {
            val controller = param(0).cast(playlistController.descriptor)
            val kind = controller.fieldOfType(INTEGER).callVirtual(INTEGER, "intValue", "()I")
            controller.call(removePlaylist, param(1), staticField(manualRequest), kind)
            returnVoid()
        }
        SaveToDeviceMenu.runCommand.implement {
            param(0).cast(menuRowRouter.type).call(routeCommand, parseProtobuf(command, "command", param(1)), nullObject)
            returnVoid()
        }
        offlineUpsellParams.captureAs("params", Type.String).after { SaveToDeviceMenu.onDownload(capture("params")) }
        musicActivityOnCreate.after { SaveToDevice.resumeSaves() }

        // The row reuses its view parameter's register for the item, so the view is kept from entry.
        val view = menuRowClick.reserveLocal("saveToDeviceView", Type.View)
        menuRowClick.before { local(view).assign(param(0)) }
        // A row closes the menu before it runs the item's command; Save to device runs in that place.
        menuRowClick.point { invokeInterface { params(); returns(Type.Void) } }.after {
            SaveToDeviceMenu.onClick(thisObject.field(menuRowItem), local(view), thisObject.field(menuRowRouter))
        }
    }
}

// The list the app keeps single downloaded songs in.
private const val SINGLE_TRACKS = "PPSV"
private const val INTEGER = "java.lang.Integer"

// Removes a downloaded song the way the app's Remove does once it is confirmed.
internal val removeTrack = method("remove track") {
    strings("Couldn't delete single track through orchestration: %s")
    params(Type.String, Type.String)
}

private val trackControllerConstructor = method("track controller constructor") {
    inClass(classTarget("track controller") { bytecode.findClass(removeTrack.owner) ?: error("The track controller is missing") })
    name("<init>")
}

private val removePlaylist = method("remove playlist") {
    strings("[Offline] Couldn't delete playlist through orchestration: %s")
    paramCount(3)
    param(0, Type.String)
}

private val playlistController = klass("playlist controller") { extends(removePlaylist.owner) }

private val playlistControllerConstructor = method("playlist controller constructor") {
    inClass(playlistController)
    name("<init>")
}

private val manualRequest = classTarget("request source") {
    bytecode.findClass(removePlaylist.parameterTypes[1]) ?: error("The request source class is missing")
}.method("<clinit>")
    .point("manual request") { string("OFFLINE_REQUEST_SOURCE_MANUAL_OFFLINE") }
    .next { opcode(Opcode.SPUT_OBJECT) }
    .field("manual request field")

private val menuSheet = klass("menu sheet") { strings("MUSIC_MENU_BOTTOM_SHEET_FRAGMENT_TAG") }

// Builds the items a menu sheet shows from the menu renderer, for the object the menu is about.
internal val menuItems = method("menu items") {
    inClass(menuSheet)
    returns(Type.List)
    paramCount(2)
    param(1, Type.Object)
}

private val menuRowClick = method("menu row click") {
    inClass(classTarget("menu row") { bytecode.findClass(bindMenuRow.owner) ?: error("The menu row class is missing") })
    name("onClick")
    params(Type.View)
}

// Runs the command of a tapped row.
private val routeCall = menuRowClick.point("menu row command") {
    invokeVirtual { paramCount(2); hasParam(Type.Map); returns(Type.Void) }
}
private val routeCommand = routeCall.callee("route command")
private val menuRowRouter = routeCall.writer(0, "menu row router").field("menu row router field")

private val menuRowItem = menuRowClick.point("menu row item") { opcode(Opcode.IGET_OBJECT) }.field("menu row item field")

private val menuItem = classTarget("menu item") {
    bytecode.findClass(menuRowItem.type) ?: error("The menu item class is missing")
}
