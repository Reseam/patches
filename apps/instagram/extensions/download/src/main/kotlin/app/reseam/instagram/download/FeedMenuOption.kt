// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeedMenuOption")

package app.reseam.instagram.download

import app.reseam.runtime.Export

@Export external fun option(row: Any): Any?

@Export fun setLabel(row: Any, label: String) {}

@Export
fun hasOption(options: List<*>?, option: Any?): Boolean {
    if (options == null || option == null) return false
    return options.any { it === option || it != null && rowOption(it) === option }
}

@Export
fun labelOption(options: List<*>?, labelled: Any?, label: String) {
    if (options == null || labelled == null) return
    options.forEach { row ->
        try {
            if (row != null && option(row) === labelled) {
                setLabel(row, label)
            }
        } catch (_: ClassCastException) {}
    }
}

@Export
fun withOption(options: List<*>?, option: Any?): List<*>? {
    if (options == null || option == null || options.contains(option)) return options
    return options + option
}

private fun rowOption(row: Any): Any? =
    try {
        option(row)
    } catch (_: ClassCastException) {
        null
    }
