// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import android.content.Context
import java.io.File

internal fun Context.themeFile(name: String): File =
    File(filesDir, "reseam-patches/discord-themes/$name")
