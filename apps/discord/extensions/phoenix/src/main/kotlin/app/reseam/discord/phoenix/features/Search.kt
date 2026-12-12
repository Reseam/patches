// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Search")

package app.reseam.discord.phoenix.features

import android.text.format.DateFormat as AndroidDateFormat
import android.text.format.DateUtils
import app.reseam.discord.phoenix.bridge.Gate
import app.reseam.discord.phoenix.snowflakeTime
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.text
import app.reseam.runtime.Export
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// The day as Discord dates its chat, 12/06/2026 in English, in the order of the phone's language.
private val CHAT_DATE = AndroidDateFormat.getBestDateTimePattern(Locale.getDefault(), "MMddyyyy")

@Export
fun fullSearchDates(gate: Gate) = gate {
    Views.edit(SearchResultTime) { message ->
        val time = Date(snowflakeTime(message))
        val clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(time)
        text = if (DateUtils.isToday(time.time)) clock else "${SimpleDateFormat(CHAT_DATE).format(time)} $clock"
        accessibilityLabel = DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(time)
    }
}
