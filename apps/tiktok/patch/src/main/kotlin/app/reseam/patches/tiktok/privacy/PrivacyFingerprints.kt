// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.privacy

import app.reseam.patch.Type
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods

private const val COROUTINE_CONTEXT = "Lkotlin/coroutines/CoroutineContext;"
private val TELEMETRY_CALLS =
    setOf("onEvent", "onEventV3", "onMiscEvent", "onInternalEventV3", "flush", "flushAsync")

// The API has no query for a set of names, so the AppLog event and flush overloads are picked by
// name within the class.
internal val telemetry =
    klass("com.bytedance.applog.AppLog").methods("telemetry") {
        custom { name in TELEMETRY_CALLS }
    }

private val statsReport =
    klass("com.ss.android.ugc.aweme.feed.api.AwemeStatsApi\$AwemeStatsService")
        .method("awemeStatsReport")

// Both watch reporters send the stats report request; the static initializer only creates the
// service.
internal val watchReports =
    klass("com.ss.android.ugc.aweme.feed.api.AwemeStatsApi").methods("watchReports") {
        calls(statsReport)
    }

// Of the timer's two String handlers, only the sender launches a coroutine.
internal val sendTyping =
    method("sendTyping") {
        inClass(klass("com.ss.android.ugc.aweme.im.typingindicator.timer.TypingStatusSenderTimer"))
        params(Type.String)
        callsMethod { COROUTINE_CONTEXT in parameterTypes }
    }

internal val saveHistory = method("saveHistory") { strings("block search history, source:") }

// Older releases also keep a per-user store of manual search times beside the history; TikTok
// dropped it, and nothing replaced its call, by 47.9.3.
internal const val MANUAL_SEARCH_STORE =
    "com.ss.android.ugc.aweme.search.pages.middlepage.history.ManualSearchPvStore"

internal val recordSearch =
    method("recordSearch") {
        inClass(klass(MANUAL_SEARCH_STORE))
        params(Type.String, Type.String)
    }
