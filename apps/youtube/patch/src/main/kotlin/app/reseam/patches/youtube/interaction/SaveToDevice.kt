// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.PointTarget
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.section
import app.reseam.patches.bundle.addNativeLibrary
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.mainActivityOnCreate
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.commandRouter
import app.reseam.patches.youtube.internal.intentResolverConstructor
import app.reseam.patches.youtube.internal.mainActivityHook
import app.reseam.patches.youtube.internal.menuSheetTap
import app.reseam.patches.youtube.internal.navigationEndpoint
import app.reseam.patches.youtube.internal.routeEndpoint
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.protobufBytes
import app.reseam.patches.youtubesavetodevice.saveNewDownloads
import app.reseam.patches.youtubesavetodevice.useOneTransferExecutor
import app.reseam.savetodevice.settings.SaveToDeviceSettings
import app.reseam.savetodevice.settings.SaveToDeviceStrings
import app.reseam.youtube.downloads.bindings.SaveToDeviceMenu
import app.reseam.youtube.savetodevice.bindings.SaveToDevice
import app.reseam.youtubesavetodevice.settings.SaveFormatSettings

private const val LIST_POPUP_WINDOW = "android.widget.ListPopupWindow"

// The kind of offline entity a video is.
private const val VIDEO_ENTITY = 261
private const val MENU = "android.view.Menu"
private const val SPARSE_ARRAY = "android.util.SparseArray"

val saveToDevice = patch(YouTubePatchStrings.saveToDevice) {
    description(YouTubePatchStrings.saveToDeviceDescription)
    compatibleWith(YOUTUBE)
    dependsOn(youTubeSettings, mainActivityHook, commandRouter, unlockDownloads)
    settings(
        youTubeSettings,
        section(
            YouTubeSettingsPages.Downloads,
            SaveToDeviceStrings.sectionSaveToDevice,
            SaveToDeviceSettings.saveFolder,
            SaveFormatSettings.saveAs,
            SaveToDeviceSettings.saveNewDownloads,
        ),
    )

    execute {
        saveNewDownloads()
        useOneTransferExecutor()
        addNativeLibrary("reseam_mp3")

        // Every menu for a downloaded video adds Delete from downloads, built from the menu's item for the video;
        // Save to device follows it, built from the Delete item.
        val deleteAdds = menuItemAdds("remove_offline")
        val deleteItem = deleteAdds.first().previous { invokeStatic { hasParam(Type.Context) } }
        val menuItem = classTarget("menu item") {
            bytecode.findClass(deleteItem.callee().returnType) ?: error("The menu item class is missing")
        }
        SaveToDeviceMenu.itemBytes.implement { returnValue(protobufBytes(param(0).cast(menuItem.descriptor))) }
        SaveToDeviceMenu.parseItem.implement { returnValue(parseProtobuf(menuItem, "menu item", param(0))) }

        deleteAdds.forEach { add -> add.addAfter { SaveToDeviceMenu.saveItem(it) } }
        // Menus for other videos have Download instead, under a label that newer releases replace.
        menuItemAdds("menu_add_to_offline", "add_video_to_offline").forEach { add -> add.addAfter { SaveToDeviceMenu.newSaveItem(it) } }

        // A page's options menu is filled from its items' titles; the items keep their commands to themselves.
        val pageMenuItems = bytecode.classesImplementing(pageMenuItemTitle.owner)
            .filter { item -> item.instanceFields.any { it.fieldType == navigationEndpoint.descriptor } }
            .mapNotNull { it.method(pageMenuItemTitle.name, pageMenuItemTitle.proto) }
        check(pageMenuItems.isNotEmpty()) { "No page menu item holds a command" }
        pageMenuItems.forEach { title ->
            methodTarget("page menu item ${title.owner}") { title }.after {
                val command = thisObject.fieldOfType(navigationEndpoint.descriptor)
                whenNotNull(command) { SaveToDeviceMenu.onPageMenuItem(protobufBytes(command)) }
            }
        }
        createPageMenu.before { SaveToDeviceMenu.onPageMenu() }
        createPageMenu.after { SaveToDeviceMenu.addToPageMenu(paramOfType(MENU), paramOfType(SPARSE_ARRAY)) }

        downloadActionRequest.before { SaveToDeviceMenu.onVideoDownload(protobufBytes(param(0))) }
        offlinePlaylistAction.before { SaveToDeviceMenu.onPlaylistDownload(protobufBytes(param(0))) }
        videoControllerConstructor.after { SaveToDeviceMenu.setVideoController(thisObject) }
        SaveToDeviceMenu.removeVideo.implement {
            param(0).cast(removeVideo.owner).call(removeVideo, param(1), int(VIDEO_ENTITY))
            returnVoid()
        }
        playlistControllerConstructor.after { SaveToDeviceMenu.setPlaylistController(thisObject) }
        SaveToDeviceMenu.removePlaylist.implement {
            param(0).cast(removePlaylist.owner).call(removePlaylist, param(1))
            returnVoid()
        }
        intentResolverConstructor.after { SaveToDeviceMenu.onCommandsReady() }
        mainActivityOnCreate.after {
            SaveToDevice.resumeSaves()
            SaveToDeviceMenu.followDownloadItems()
        }

        // Menus close before a tapped item's command runs; Save to device runs after, in the menu's activity.
        val rowItem = menuSheetTap.point { opcode(Opcode.IGET_OBJECT); field { type(menuItem.descriptor) } }.field("menu row item")
        menuSheetTap.after {
            whenInstanceOf(param(0), rowItem.owner) { SaveToDeviceMenu.onClick(param(0).cast(rowItem.owner).field(rowItem)) }
        }
        // Popup rows take the command from the item with one helper, whether they keep the item typed or not.
        menuItemClicks.all.also { check(it.isNotEmpty()) { "No popup row routes its item" } }.forEach { click ->
            val item = click.reserveLocal("saveToDeviceItem", Type.Object)
            click.point { invokeStatic { params(menuItem.descriptor) } }.captureArgumentAs("item", 0).before {
                local(item).assign(capture("item"))
            }
            click.after { SaveToDeviceMenu.onClick(local(item)) }
        }
    }
}

// Where menus add their item that shows the first of the string [labels] the app has, to a list or to a list builder.
private fun PatchRuntime.menuItemAdds(vararg labels: String): List<PointTarget> {
    val text = labels.firstNotNullOfOrNull { resources.id("string", it) }?.toLong() ?: error("string/${labels.last()} missing")
    return methods("menus with ${labels.last()}") { literals(text) }.points("${labels.last()} item added") {
        literal(text)
        then(within = 4) { invokeStatic { hasParam(Type.Context) } }
        then(within = 2) { invoke { params(Type.Object) } }
    }.all.also { check(it.isNotEmpty()) { "No menu adds ${labels.last()}" } }
}

// Adds the item that [item] makes from the added one, when it makes one.
private fun PointTarget.addAfter(item: CodeScope.(ValueRef) -> ValueRef) {
    val ref = checkNotNull(instruction.methodRef)
    val toList = instruction.opcode in listOf(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_INTERFACE_RANGE)
    captureArgumentAs("menu", 0).captureArgumentAs("added", 1).after {
        val save = item(capture("added"))
        whenNotNull(save) {
            if (toList) capture("menu").callInterface(ref.definingClass, ref.name, ref.proto, save)
            else capture("menu").callVirtual(ref.definingClass, ref.name, ref.proto, save)
        }
    }
}

// Fills a page's options menu with its items.
private val createPageMenu = method("create page menu") {
    strings("Unhandled menu item %s")
    hasParam(MENU)
    hasParam(SPARSE_ARRAY)
}

private val pageMenuItemTitle = createPageMenu.point { invokeInterface { params(); returns(Type.CharSequence) } }.callee()

// Removes a download at once; the app's Delete from downloads waits for its Undo. The app's own controller extends the
// library's, which logs the same.
private val removeVideo = method("remove video") {
    stringsStartingWith("[Offline]")
    params(Type.String, Type.Int)
    returns(Type.Void)
    custom { classDef.superclass != "Ljava/lang/Object;" }
}

private val videoControllerConstructor = method("video controller constructor") {
    inClass(classTarget("video controller") { bytecode.findClass(removeVideo.owner) ?: error("The video controller is missing") })
    name("<init>")
}

private val playlistController = classTarget("playlist controller") {
    val remove = offlinePlaylistAction.point("playlist removal") { invokeVirtual { paramCount(2); hasParam(Type.String); returns(Type.Void) } }
    bytecode.findClass(remove.callee().owner) ?: error("The playlist controller is missing")
}

private val playlistControllerConstructor = method("playlist controller constructor") {
    inClass(playlistController)
    name("<init>")
}

private val removePlaylist = method("remove playlist") {
    inClass(playlistController)
    stringsStartingWith("[Offline]")
    params(Type.String)
    returns(Type.Void)
}

private val offlinePlaylistAction = method("offline playlist action") {
    stringsStartingWith("Object is not an offlineable playlist: ")
    hasParam(Type.Map)
}

private val menuPopup = klass("menu popup") {
    strings("anchor_view")
    hasInstanceField(LIST_POPUP_WINDOW)
}

private val popupDismiss = method("menu popup dismiss") {
    inClass(menuPopup)
    params()
    returns(Type.Void)
    calls { owner(LIST_POPUP_WINDOW); name("dismiss") }
}

// The popup rows' tap handlers, the callers of the popup's dismiss that also route a command.
private val menuItemClicks = methods("menu item clicks") {
    calls(popupDismiss)
    calls(routeEndpoint)
    paramCount(1)
    returns(Type.Void)
}
