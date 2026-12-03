// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("TransferExecutors")

package app.reseam.youtube.savetodevice

import app.reseam.runtime.Export

@Export external fun transferExecutor(manager: Any): Any

@Export
fun oneTransferExecutor(manager: Any): Any = synchronized(manager) { transferExecutor(manager) }
