// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("CallButtons")

package app.reseam.messenger.chat

import app.reseam.runtime.Export
import com.google.common.collect.ImmutableList
import java.util.Collections
import java.util.WeakHashMap

private val callButtons = Collections.newSetFromMap(WeakHashMap<Any, Boolean>())

@Export
fun mark(button: Any?) {
    if (button != null) callButtons.add(button)
}

@Export
fun withoutCalls(buttons: ImmutableList<Any?>): ImmutableList<Any?> = ImmutableList.copyOf(buttons.filterNot { it in callButtons })
