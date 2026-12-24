// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import app.reseam.discord.settings.DiscordStrings
import app.reseam.runtime.ui.TypeStyle
import app.reseam.runtime.ui.Ui

internal const val BRAND_COLOR = 0x5865F2
private const val ON_BRAND_COLOR = 0xFFFFFF
private val STATUS_COLORS = listOf(0x23A55A, 0xF0B232, 0xF23F43)

/** A small message in a theme's colors, as Phoenix draws them over the theme's base. */
internal class ThemePreview(private val ui: Ui, private val palette: DiscordPalette) : LinearLayout(ui.context) {
    private val name = text("", ui.type.titleMedium)
    private val message = text(DiscordStrings.previewMessage, ui.type.bodyMedium)
    private val muted = text(DiscordStrings.previewMuted, ui.type.bodyMedium)
    private val link = text(DiscordStrings.previewLink, ui.type.bodyMedium)
    private val button = text(DiscordStrings.previewButton, ui.type.labelLarge).apply { setPadding(ui.px(16f), ui.px(8f), ui.px(16f), ui.px(8f)) }
    private val statuses = STATUS_COLORS.map { View(context) }
    private val card = LinearLayout(context).apply {
        orientation = VERTICAL
        setPadding(ui.px(12f), ui.px(12f), ui.px(12f), ui.px(12f))
        listOf(name, message, muted, link).forEach(::addView)
    }

    init {
        orientation = VERTICAL
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        setPadding(ui.px(12f), ui.px(12f), ui.px(12f), ui.px(12f))
        addView(card, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(
            LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(button)
                statuses.forEach { addView(it, LayoutParams(ui.px(16f), ui.px(16f)).apply { marginStart = ui.px(12f) }) }
            },
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = ui.px(12f) },
        )
    }

    fun show(theme: ThemeDocument) {
        fun themed(color: Int) = palette.themed(color, theme)
        val base = theme.base
        background = ui.shape(themed(base.surface), 12f).apply { setStroke(ui.px(1f), ui.colors.outlineVariant) }
        card.background = ui.shape(themed(base.card), 8f)
        name.text = theme.name
        name.setTextColor(themed(base.text))
        message.setTextColor(themed(base.text))
        muted.setTextColor(themed(base.muted))
        link.setTextColor(themed(base.link))
        button.setTextColor(themed(ON_BRAND_COLOR))
        button.background = ui.shape(themed(BRAND_COLOR), 8f)
        statuses.zip(STATUS_COLORS) { status, color -> status.background = ui.shape(themed(color), 8f) }
    }

    private fun text(value: String, style: TypeStyle): TextView = ui.text(value, style, 0)
}
