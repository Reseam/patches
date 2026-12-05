// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("LayoutExperiments")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.settings.AdvancedSettings
import org.chromium.net.UrlRequest

private val experimentStateHeaders =
    setOf("X-Youtube-Cold-Config-Data", "X-Youtube-Cold-Hash-Data", "X-Youtube-Hot-Hash-Data")

@Export
fun addHeader(request: UrlRequest.Builder, name: String, value: String): UrlRequest.Builder =
    if (AdvancedSettings.disableLayoutExperiments.value && name in experimentStateHeaders) request
    else request.addHeader(name, value)
