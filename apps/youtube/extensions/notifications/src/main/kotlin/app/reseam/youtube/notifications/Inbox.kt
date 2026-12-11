// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.notifications

import android.content.Context
import android.os.Build
import app.reseam.bundle.openHttp
import app.reseam.bundle.send
import java.io.IOException
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

private const val BROWSE = "https://youtubei.googleapis.com/youtubei/v1/browse?prettyPrint=false"
// Asks the server for the inbox entries alone; without it a check downloads megabytes of layout.
private const val FIELDS = "contents.singleColumnBrowseResultsRenderer.tabs.tabRenderer.content.sectionListRenderer" +
    ".contents.itemSectionRenderer.contents.elementRenderer.newElement.type.componentType.model" +
    ".inboxNotificationModel.inboxNotification(read,entityKeys.unseenIndicatorEntityKey,metadata(header.content," +
    "shortMessageFormatted.content),onTap.innertubeCommand(watchEndpoint.videoId,reelWatchEndpoint.videoId)," +
    "avatar.image.sources.url)"

internal class InboxItem(val id: String, val channel: String, val message: String, val link: String?, val avatar: String?)

internal fun inbox(context: Context, token: String): List<InboxItem> {
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
    val locale = Locale.getDefault()
    val client = JSONObject()
        .put("clientName", "ANDROID")
        .put("clientVersion", version)
        .put("androidSdkVersion", Build.VERSION.SDK_INT)
        .put("hl", locale.language)
        .put("gl", locale.country)
    val body = JSONObject().put("context", JSONObject().put("client", client)).put("browseId", "FEnotifications_inbox")
    val response = openHttp(BROWSE) {
        requestMethod = "POST"
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("X-Goog-FieldMask", FIELDS)
        setRequestProperty("X-YouTube-Client-Name", "3")
        setRequestProperty("X-YouTube-Client-Version", version)
        send(body.toString().toByteArray())
        if (responseCode != 200) throw IOException("Inbox request answered $responseCode")
        JSONObject(inputStream.bufferedReader().readText())
    }
    return buildList { collect(response, this) }
}

private fun collect(node: Any?, into: MutableList<InboxItem>) {
    when (node) {
        is JSONObject -> {
            node.optJSONObject("inboxNotificationModel")?.optJSONObject("inboxNotification")?.let { item ->
                if (!item.optBoolean("read")) inboxItem(item)?.let(into::add)
            }
            node.keys().forEach { collect(node.opt(it), into) }
        }
        is JSONArray -> for (index in 0 until node.length()) collect(node.opt(index), into)
    }
}

// The unseen indicator's key wraps the notification's own id; other identifiers change per response.
private fun inboxItem(item: JSONObject): InboxItem? {
    val metadata = item.optJSONObject("metadata") ?: return null
    val command = item.optJSONObject("onTap")?.optJSONObject("innertubeCommand")
    return InboxItem(
        id = item.optJSONObject("entityKeys")?.optString("unseenIndicatorEntityKey")?.ifEmpty { null } ?: return null,
        channel = metadata.optJSONObject("header")?.optString("content").orEmpty(),
        message = metadata.optJSONObject("shortMessageFormatted")?.optString("content").orEmpty(),
        link = command?.optJSONObject("watchEndpoint")?.optString("videoId")?.ifEmpty { null }
            ?.let { "https://www.youtube.com/watch?v=$it" }
            ?: command?.optJSONObject("reelWatchEndpoint")?.optString("videoId")?.ifEmpty { null }
                ?.let { "https://www.youtube.com/shorts/$it" },
        avatar = item.optJSONObject("avatar")?.optJSONObject("image")?.optJSONArray("sources")?.optJSONObject(0)
            ?.optString("url")?.ifEmpty { null },
    )
}
