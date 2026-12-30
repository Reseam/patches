// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.controls

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import app.reseam.bundle.identifier
import app.reseam.youtube.core.dp

class SheetChoice(val label: String, val icon: Drawable?, val choose: () -> Unit)

fun showChoiceSheet(context: Context, title: CharSequence, choices: List<SheetChoice>) {
    val list =
        ListView(context).apply {
            adapter = ChoiceAdapter(context, choices)
            divider = null
        }
    val content =
        createContent(context).apply {
            addView(sheetText(context, title, 16f).apply { padAsSheetRow() })
            addView(list)
        }
    val dialog = createSheetDialog(context, content)
    list.setOnItemClickListener { _, _, position, _ ->
        dialog.dismiss()
        choices[position].choose()
    }
    dialog.show()
}

fun sheetChoice(context: Context, label: String, icon: String, choose: () -> Unit) = SheetChoice(label, sheetIcon(context, icon), choose)

fun sheetIcon(context: Context, name: String): Drawable =
    checkNotNull(context.getDrawable(context.identifier(name, "drawable"))).mutate().apply {
        setTint(foregroundColor(context))
    }

private class ChoiceAdapter(context: Context, choices: List<SheetChoice>) :
    ArrayAdapter<SheetChoice>(context, 0, choices) {
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val choice = checkNotNull(getItem(position))
        return LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            padAsSheetRow()
            addView(
                ImageView(context).apply { setImageDrawable(choice.icon) },
                LinearLayout.LayoutParams(dp(24f), dp(24f)).apply { marginEnd = dp(24f) },
            )
            addView(sheetText(context, choice.label, 16f))
        }
    }
}
