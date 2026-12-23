// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ShortsHistory")

package app.reseam.youtube.shorts

import app.reseam.runtime.Export

/** Whether [report], the address that tells YouTube a video plays, is for a Short in the Shorts player. */
@Export fun isShortsReport(report: Any): Boolean = "el=shortspage" in report.toString()
