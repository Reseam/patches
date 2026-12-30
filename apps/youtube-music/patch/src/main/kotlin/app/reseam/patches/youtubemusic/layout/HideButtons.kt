// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.layout

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtubecommon.hideById
import app.reseam.patches.youtubecommon.mediaRouteButton
import app.reseam.patches.youtubemusic.YouTubeMusicPatchStrings
import app.reseam.patches.youtubemusic.core.YOUTUBE_MUSIC
import app.reseam.patches.youtubemusic.core.YouTubeMusicSettingsPages
import app.reseam.patches.youtubemusic.core.youTubeMusicSettings
import app.reseam.youtubemusic.layout.bindings.ToolbarButtons
import app.reseam.youtubemusic.settings.YouTubeMusicSettings
import app.reseam.youtubemusic.settings.YouTubeMusicStrings

private val ASK_MUSIC_BUTTONS = listOf("ask_music_global_entry_button", "mini_player_ask_music_global_entry_button", "fullscreen_ask_music_global_entry_button")

val hideButtons = patch(YouTubeMusicPatchStrings.hideButtons) {
    description(YouTubeMusicPatchStrings.hideButtonsDescription)
    compatibleWith(YOUTUBE_MUSIC)
    settings(
        youTubeMusicSettings,
        with(YouTubeMusicSettings) {
            section(YouTubeMusicSettingsPages.Interface, YouTubeMusicStrings.sectionButtons,
                hideCastButton, hideAskMusicButton, hideSearchButton, hideHistoryButton, hideActivityFeedButton)
        },
    )

    execute {
        // Every cast button is a MediaRouteButton, wherever the app places it.
        gate(YouTubeMusicSettings.hideCastButton) {
            mediaRouteButton.method("setVisibility") { params(Type.Int) }.before { param(0).assign(int(VIEW_GONE)) }
            mediaRouteButton.method("onAttachedToWindow").after {
                thisObject.callVirtual("android.view.View", "setVisibility", "(I)V", int(VIEW_GONE))
            }
        }
        ASK_MUSIC_BUTTONS.forEach { hideById(it, YouTubeMusicSettings.hideAskMusicButton) }
        hideById("action_search", YouTubeMusicSettings.hideSearchButton)
        hideById("history_menu_item", YouTubeMusicSettings.hideHistoryButton)
        // The lookups above hide each item once; pages show them again through setVisible.
        bytecode.redirectCalls("android.view.MenuItem", "setVisible", ToolbarButtons.setVisible)

        // Server-sent toolbar buttons, the activity feed among them, are added one at a time by
        // the method that builds their top_bar_menu_item view.
        val itemLayout = resources.id("layout", "top_bar_menu_item")?.toLong() ?: error("layout/top_bar_menu_item is missing")
        val itemView = method("topBarItemView") { literals(itemLayout); returns(Type.View) }
        val addServerButton = method("addServerButton") {
            hasParam("android.view.Menu")
            calls(klass(itemView.owner).method("<init>"))
            calls { owner("android.view.Menu"); name("add") }
        }
        gate(YouTubeMusicSettings.hideActivityFeedButton) {
            addServerButton.alwaysReturn()
        }
    }
}
