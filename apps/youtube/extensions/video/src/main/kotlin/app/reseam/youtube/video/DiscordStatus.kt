// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("DiscordStatus")

package app.reseam.youtube.video

import app.reseam.discordstatus.DiscordActivity
import app.reseam.runtime.Export
import app.reseam.youtube.playback.PlayingOnDiscord

@Export fun showPlayback() = PlayingOnDiscord(DiscordActivity.WATCHING, "YouTube") { !VideoInformation.lastVideoIdIsShort }.start()
