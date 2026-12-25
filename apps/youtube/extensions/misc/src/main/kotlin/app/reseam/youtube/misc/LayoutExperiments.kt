// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LayoutExperiments")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.core.Proto
import app.reseam.youtube.settings.AdvancedSettings
import org.chromium.net.UrlRequest

private val experimentStateHeaders =
    setOf("X-Youtube-Cold-Config-Data", "X-Youtube-Cold-Hash-Data", "X-Youtube-Hot-Hash-Data")

@Export
fun addHeader(request: UrlRequest.Builder, name: String, value: String): UrlRequest.Builder =
    if (AdvancedSettings.disableLayoutExperiments.value && name in experimentStateHeaders) request
    else request.addHeader(name, value)

// The cold config data, the cold hash and the hot hash of the request's config info.
private val experimentStateFields = mapOf<Int, ByteArray?>(1 to null, 3 to null, 5 to null)

@Export fun withoutExperimentState(configInfo: ByteArray): ByteArray = Proto.replace(configInfo, experimentStateFields)
