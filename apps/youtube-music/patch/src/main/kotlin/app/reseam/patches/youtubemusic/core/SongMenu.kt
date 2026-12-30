// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.core

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.patches.youtubecommon.parseProtobuf
import app.reseam.patches.youtubecommon.playingVideo
import app.reseam.youtubemusic.player.bindings.SongMenu

/** Lets extensions add rows to the menu of the song that plays. */
internal val songMenu = patch {
    compatibleWith(YOUTUBE_MUSIC)
    dependsOn(playingVideo)

    execute {
        SongMenu.parseItem.implement { returnValue(parseProtobuf(menuItem, "menu item", param(0))) }

        // The row reuses its view parameter's register for the item, so the view is kept from entry.
        val view = menuRowClick.reserveLocal("songMenuView", Type.View)
        menuRowClick.before { local(view).assign(param(0)) }
        menuRowClick.point { invokeInterface { params(); returns(Type.Void) } }.after {
            SongMenu.onClick(thisObject.field(menuRowItem), local(view))
        }
    }
}
