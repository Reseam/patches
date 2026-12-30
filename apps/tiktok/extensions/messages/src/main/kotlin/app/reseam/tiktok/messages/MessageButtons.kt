// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MessageButtons")

package app.reseam.tiktok.messages

import app.reseam.runtime.Export

/** Keeps [items] itself when it has no button to hide: TikTok marks some lists by their class. */
@Export
fun withoutMessageButtons(items: List<Any>): List<Any> =
    if (items.none(::isMessageButton)) items else items.filterNot(::isMessageButton)

@Export external fun isMessageButton(item: Any): Boolean
