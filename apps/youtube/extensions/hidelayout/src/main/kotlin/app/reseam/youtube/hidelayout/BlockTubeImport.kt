// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BlockTube")

package app.reseam.youtube.hidelayout

import android.app.Activity
import android.content.Context
import app.reseam.bundle.FileRequest
import app.reseam.runtime.Export
import app.reseam.youtube.core.Channels
import app.reseam.youtube.core.showToast
import app.reseam.youtube.settings.FilterSettings
import app.reseam.youtube.settings.YouTubeStrings
import java.io.InputStream
import org.json.JSONException
import org.json.JSONObject

// The browser saves the export without a type of its own.
class BlockTubeImport : FileRequest("*/*") {
    override fun read(context: Context, file: InputStream) = importFilters(file)
}

@Export fun importBlockTube(activity: Activity) = BlockTubeImport().start(activity)

private const val COMMENT = "//"

private fun importFilters(file: InputStream) {
    val filters = try {
        JSONObject(file.bufferedReader().readText()).getJSONObject("filterData")
    } catch (_: JSONException) {
        showToast(YouTubeStrings.blockTubeUnreadable)
        return
    }
    val channels = filters.entries("channelId")
    val (titlePatterns, titleWords) = filters.entries("title").partition(::isPattern)
    val (namePatterns, nameWords) = filters.entries("channelName").partition(::isPattern)
    // One list of phrases serves videos and comments, so words meant for comments alone would hide videos.
    val commentFilters = filters.entries("comment")
    BlockedChannels.add(channels.map { Channels.Channel(it) })
    // BlockTube matches whole words, which our phrases do in quotes. A card holds its video's id like a word.
    val imported = (titleWords + nameWords + filters.entries("videoId")).map(::quoted) + titlePatterns
    val phrases = FilterSettings.hideKeywordContentPhrases
    phrases.value = (phrases.value.lines() + imported).filter(String::isNotBlank).distinct().joinToString("\n")
    if (imported.isNotEmpty())
        listOf(FilterSettings.hideKeywordContentHome, FilterSettings.hideKeywordContentSubscriptions, FilterSettings.hideKeywordContentSearch).forEach { it.value = true }
    showToast(YouTubeStrings.blockTubeImported(channels.size, imported.size, namePatterns.size + commentFilters.size))
}

private fun quoted(word: String) = "\"$word\""

private fun JSONObject.entries(name: String): List<String> {
    val lines = optJSONArray(name) ?: return emptyList()
    return List(lines.length()) { lines.getString(it).trim() }.filterNot { it.isEmpty() || it.startsWith(COMMENT) }
}
