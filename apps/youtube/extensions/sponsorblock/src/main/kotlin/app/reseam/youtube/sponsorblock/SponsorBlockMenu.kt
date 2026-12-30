// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.sponsorblock

import android.app.AlertDialog
import app.reseam.youtube.controls.sheetChoice
import app.reseam.youtube.controls.showChoiceSheet
import app.reseam.youtube.settings.VideoSettings
import app.reseam.youtube.settings.YouTubeStrings

internal fun showSponsorBlockMenu(overlay: SponsorBlockOverlay) {
    val context = overlay.context
    showChoiceSheet(
        context,
        YouTubeStrings.sponsorblockTitle,
        listOfNotNull(
            sheetChoice(context, YouTubeStrings.sponsorblockNewSegment, "yt_outline_pencil_black_24", overlay::openPanel)
                .takeIf { VideoSettings.sbCreateNewSegment.value },
            sheetChoice(context, YouTubeStrings.sponsorblockSegmentsAndVoting, "yt_outline_list_view_black_24") {
                showSponsorBlockSegments(context)
            },
            sheetChoice(context, YouTubeStrings.sponsorblockStatistics, "yt_outline_bar_graph_black_24") {
                showSponsorBlockStats(context, overlay)
            },
            sheetChoice(context, YouTubeStrings.sponsorblockAbout, "yt_outline_info_circle_black_24") {
                AlertDialog.Builder(context)
                    .setTitle(YouTubeStrings.sponsorblockTitle)
                    .setMessage(YouTubeStrings.sponsorblockAboutMessage)
                    .setPositiveButton(YouTubeStrings.sponsorblockOk, null)
                    .show()
            },
        ),
    )
}
