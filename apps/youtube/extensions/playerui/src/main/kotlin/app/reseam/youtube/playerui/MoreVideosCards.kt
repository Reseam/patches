// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("MoreVideosCards")

package app.reseam.youtube.playerui

import android.graphics.Outline
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import app.reseam.runtime.Export
import app.reseam.youtube.core.dp

/** YouTube replaces the child listener of every list, so new cards are found after a layout and a scroll. */
@Export
fun roundCards(list: View) =
    with(list as ViewGroup) {
        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> roundChildren() }
        setOnScrollChangeListener { _, _, _, _, _ -> roundChildren() }
    }

private fun ViewGroup.roundChildren() =
    repeat(childCount) {
        getChildAt(it).apply {
            outlineProvider = cardOutline
            clipToOutline = true
        }
    }

/** A card fills its item up to a margin. The other kind of item is a picture with round corners and text below it. */
private val cardOutline =
    object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            val card = (view as ViewGroup).getChildAt(0)
            if (card != null && view.height - card.bottom < 2 * card.top)
                outline.setRoundRect(card.left, card.top, card.right, card.bottom, dp(16f).toFloat())
            else outline.setRect(0, 0, view.width, view.height)
        }
    }
