// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("StoriesRow")

package app.reseam.tiktok.inbox

import app.reseam.runtime.Export

@Export fun withoutSuggested(items: List<Any>): List<Any> = items.filterNot(::isSuggested)

@Export external fun isSuggested(item: Any): Boolean
