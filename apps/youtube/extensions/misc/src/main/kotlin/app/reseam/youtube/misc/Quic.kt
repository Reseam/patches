// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Quic")

package app.reseam.youtube.misc

import app.reseam.runtime.Export
import app.reseam.youtube.settings.AdvancedSettings
import org.chromium.net.ExperimentalCronetEngine

@Export
fun enableQuic(builder: ExperimentalCronetEngine.Builder, enable: Boolean): ExperimentalCronetEngine.Builder =
    builder.enableQuic(enable && !AdvancedSettings.disableQuic.value)
