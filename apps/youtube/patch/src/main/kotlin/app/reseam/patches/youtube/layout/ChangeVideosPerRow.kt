// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.invoke
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.YouTubePatchStrings
import app.reseam.patches.youtube.core.YOUTUBE_PACKAGE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.patches.youtube.internal.browsePageHook
import app.reseam.youtube.hidelayout.bindings.FeedColumns
import app.reseam.youtube.settings.FeedSettings
import app.reseam.youtube.settings.YouTubeStrings

val changeVideosPerRow = patch(YouTubePatchStrings.changeVideosPerRow) {
    description(YouTubePatchStrings.changeVideosPerRowDescription)
    compatibleWith(YOUTUBE_PACKAGE("21.23.492", "21.40.166", "21.51.370"))
    dependsOn(browsePageHook)
    settings(
        youTubeSettings,
        section(YouTubeSettingsPages.Feed, YouTubeStrings.sectionFeed, FeedSettings.videosPerRowPortrait, FeedSettings.videosPerRowLandscape),
    )

    execute {
        columnsStored.captureAs("columns", Type.Int)
            .before { capture("columns").assign(FeedColumns.feedColumns(capture("columns"), param(0), param(1))) }
    }
}

private val feedLayout = klass("feed layout") {
    strings("responsive_signal_block_without_key")
    custom { methods.any { it.parameterTypes == listOf("I", "I") && it.returnType == "V" } }
}

private val columnsField = method("feed columns getter") {
    inClass(feedLayout)
    params()
    returns(Type.Int)
}.point { opcode(Opcode.IGET) }.field("feed columns")

private val feedMeasured = method("feed measured") {
    inClass(feedLayout)
    params(Type.Int, Type.Int)
    returns(Type.Void)
}

private val columnsStored = feedMeasured.point("feed columns") {
    opcode(Opcode.IPUT)
    field { owner(columnsField.owner); name(columnsField.name) }
}
