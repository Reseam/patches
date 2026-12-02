// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("SearchHistory")

package app.reseam.facebook.privacy

import app.reseam.facebook.settings.PrivacySettings
import app.reseam.runtime.Export
import com.google.common.util.concurrent.SettableFuture
import java.util.concurrent.Executor

// A future that never completes leaves the search in the local list and out of the account's history.
@Export
fun saveRecentSearch(client: Any?, request: Any?, executor: Executor?): SettableFuture<Any?> =
    if (PrivacySettings.disableSearchHistory.value) SettableFuture.create() else send(client, request, executor)

@Export
external fun send(client: Any?, request: Any?, executor: Executor?): SettableFuture<Any?>
