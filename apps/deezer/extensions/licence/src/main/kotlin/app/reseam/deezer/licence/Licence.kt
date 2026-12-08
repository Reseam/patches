// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Licence")

package app.reseam.deezer.licence

import app.reseam.runtime.Export
import org.json.JSONObject

private const val UNLIMITED_SKIPS = 0
private const val UNLIMITED_PLAYS = Int.MAX_VALUE
private const val ONE_DAY_SECONDS = 86_400L

@Export
fun onDemandPlayback(options: JSONObject) {
    options.put("streaming", true)
    options.put("preview", false)
    options.put("queuelist_edition", true)
    options.put("radio_skips", UNLIMITED_SKIPS)
    options.put("streaming_free", JSONObject().put("nb_tracks", UNLIMITED_PLAYS).put("period", ONE_DAY_SECONDS))
}

@Export
fun allowDownloads(options: JSONObject) {
    options.put("offline", true)
}

@Export
fun blockAds(options: JSONObject) {
    options.put("ads", false)
    options.put("ads_audio", false)
    options.put("ads_display", false)
}

@Export
fun hidePremiumUpsells(options: JSONObject) {
    options.put("can_subscribe", false)
    options.put("show_subscription_section", false)
    options.put("allow_trial_mobile", false)
    options.remove("upgrade")
}

@Export
fun parse(text: String): JSONObject? = runCatching { JSONObject(text) }.getOrNull()
