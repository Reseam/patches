// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubesavetodevice

import app.reseam.patch.PatchRuntime
import app.reseam.youtube.savetodevice.bindings.SaveToDevice

fun PatchRuntime.saveNewDownloads() = afterDownloadStatus { videoId, status -> SaveToDevice.onDownloadStatus(videoId, status) }
