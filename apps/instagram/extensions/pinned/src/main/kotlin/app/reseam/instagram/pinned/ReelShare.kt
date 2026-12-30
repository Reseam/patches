// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ReelShare")

package app.reseam.instagram.pinned

import app.reseam.runtime.Export

/** The share button is dimmed when the owner of the reel turned sharing off. */
@Export(name = "enabled") external fun sharingEnabled(share: Any?): Boolean

@Export(name = "session") external fun shareSession(share: Any?): Any?

@Export(name = "media") external fun sharedMedia(share: Any?): Any?

@Export(name = "size") external fun shareSize(share: Any?): Long

@Export(name = "margin") external fun shareMargin(share: Any?): Long
