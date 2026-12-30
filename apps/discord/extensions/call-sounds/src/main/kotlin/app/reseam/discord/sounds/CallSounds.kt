// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CallSounds")

package app.reseam.discord.sounds

import android.content.Context
import app.reseam.bundle.Logger
import app.reseam.bundle.openHttp
import app.reseam.bundle.writeAtomically
import app.reseam.runtime.Export
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection.HTTP_OK
import kotlin.concurrent.thread

private const val PACK = "sounds"
private const val TIMEOUT_MS = 10_000

private lateinit var pack: File

@Export
fun load(context: Context) {
    pack = File(context.filesDir, "reseam-patches/discord-sounds")
    thread(name = "Reseam-CallSounds", isDaemon = true) {
        try {
            downloadMissing(File(pack, PACK))
        } catch (error: IOException) {
            Logger.warn(error) { "Could not get Discord's call sounds" }
        }
    }
}

/** Where Discord finds the files of the Play pack [name], or null for a pack that isn't kept here. */
@Export fun folder(name: String): String? = if (name == PACK) pack.path else null

private fun downloadMissing(folder: File) {
    packSounds.forEach { (name, asset) ->
        val sound = File(folder, "$name.mp3")
        if (!sound.exists()) sound.writeAtomically(fetch("https://discord.com/assets/$asset.mp3"))
    }
}

private fun fetch(url: String): ByteArray = openHttp(url) {
    connectTimeout = TIMEOUT_MS
    readTimeout = TIMEOUT_MS
    if (responseCode != HTTP_OK) throw IOException("Discord answered $responseCode for $url")
    inputStream.use { it.readBytes() }
}
