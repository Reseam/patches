// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.bundle.Logger
import app.reseam.discord.giphy.Giphy
import app.reseam.discord.phoenix.host.respond
import app.reseam.discord.phoenix.rest.ListTrendingGifs
import app.reseam.discord.phoenix.rest.Rest
import app.reseam.discord.phoenix.rest.RestRequest
import app.reseam.discord.phoenix.rest.SearchGifs
import app.reseam.discord.phoenix.rest.TrackSelectedGif
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.placeholder
import app.reseam.discord.phoenix.ui.view
import java.net.HttpURLConnection.HTTP_BAD_GATEWAY
import java.net.HttpURLConnection.HTTP_NO_CONTENT
import java.net.HttpURLConnection.HTTP_OK
import java.util.concurrent.CompletableFuture
import org.json.JSONArray

private const val KLIPY = "Klipy"
private const val DEFAULT_LIMIT = 50L
private const val DEFAULT_LOCALE = "en"
private val View.namesKlipy get() = placeholder?.contains(KLIPY)

internal object GiphySearch {
    init {
        Rest.answer(SearchGifs) { it.answer(Giphy.search(it.q, (it.limit ?: DEFAULT_LIMIT).toInt(), it.locale ?: DEFAULT_LOCALE)) }
        Rest.answer(ListTrendingGifs) { it.answer(Giphy.trending((it.limit ?: DEFAULT_LIMIT).toInt(), it.locale ?: DEFAULT_LOCALE)) }
        // Discord's own provider doesn't know Giphy's GIFs.
        Rest.answer(TrackSelectedGif) { it.respond(HTTP_NO_CONTENT) }
        Views.edit(view { has({ it.namesKlipy }, true) }) { placeholder = placeholder!!.replace(KLIPY, "GIPHY") }
    }

    private fun RestRequest.answer(gifs: CompletableFuture<JSONArray>) {
        gifs.whenComplete { found, error ->
            if (error == null) {
                request.respond(HTTP_OK, found.toString().toByteArray())
            } else {
                Logger.warn(error) { "Giphy failed" }
                request.respond(HTTP_BAD_GATEWAY)
            }
        }
    }
}
