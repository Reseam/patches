// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("GhostMode")

package app.reseam.facebook.ghost

import app.reseam.facebook.settings.GhostSettings
import app.reseam.runtime.Export

// Reports the receipt as scheduled, so the mailbox logs no failure.
@Export
fun scheduleMarkRead(request: Any?, mailbox: Any?, callback: Any?): Boolean =
    GhostSettings.hideReadReceipts.value || schedule(request, mailbox, callback)

@Export
external fun schedule(request: Any?, mailbox: Any?, callback: Any?): Boolean
