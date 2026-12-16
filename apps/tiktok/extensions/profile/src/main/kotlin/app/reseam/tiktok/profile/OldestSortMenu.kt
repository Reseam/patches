// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")
@file:JvmName("OldestSortMenu")

package app.reseam.tiktok.profile

import android.content.Context
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import app.reseam.runtime.Export
import app.reseam.tiktok.settings.TikTokStrings

/** The sort TikTok keeps for Oldest, after its own Latest (0) and Popular (1). */
internal const val OLDEST_SORT = 2

private const val LATEST_SORT = 0

// How long after a tap on Oldest the sort Latest picks still counts as that tap's.
private const val CHOICE_WINDOW_MS = 1_000L

@Volatile private var oldestChosenAt = 0L

/**
 * Adds Oldest under Latest and Popular in a profile's sort [menu]. Tapping it runs Latest's own
 * handler, and [sortValue] turns the sort that handler picks into [OLDEST_SORT].
 *
 * TikTok builds the menu from one of several layouts, so the entry is a copy of the Popular row,
 * and the line between rows a copy of the menu's own.
 */
@Export
fun addEntry(menu: View?) {
    menu ?: return

    val latestId = menu.resources.getIdentifier("update_date_item", "id", menu.context.packageName)
    val latest = menu.findViewById<View>(latestId) as? ViewGroup ?: return
    val list = latest.parent as? LinearLayout ?: return

    val popular =
        (0 until list.childCount).map(list::getChildAt).lastOrNull {
            it !== latest && it.javaClass == latest.javaClass
        } as? ViewGroup ?: return

    val oldest = copy(popular) as? ViewGroup ?: return
    oldest.find(TextView::class.java)?.text = TikTokStrings.sortOldest

    val oldestTick = oldest.find(ImageView::class.java) ?: return
    oldestTick.visibility = View.GONE

    val divider = list.find(View::class.java) { it.javaClass == View::class.java }?.let(::copyDivider)
    divider?.let(list::addView)

    list.addView(oldest)
    list.layoutParams?.takeIf { it.height > 0 }?.let {
        it.height += oldest.layoutParams.space() + (divider?.layoutParams?.space() ?: 0)
        list.layoutParams = it
    }

    oldest.setOnClickListener {
        oldestChosenAt = SystemClock.uptimeMillis()
        latest.performClick()
    }

    // TikTok ticks Latest or Popular from the profile's sort, and neither for Oldest.
    val latestTick = latest.find(ImageView::class.java)
    val popularTick = popular.find(ImageView::class.java)

    list.viewTreeObserver.addOnPreDrawListener {
        val chosen = latestTick?.visibility != View.VISIBLE && popularTick?.visibility != View.VISIBLE
        oldestTick.visibility = if (chosen) View.VISIBLE else View.GONE
        true
    }
}

/** The sort a menu entry picks: [OLDEST_SORT] when the Latest pick comes from a tap on Oldest. */
@Export
fun sortValue(value: Int): Int {
    if (value != LATEST_SORT || SystemClock.uptimeMillis() - oldestChosenAt > CHOICE_WINDOW_MS)
        return value

    oldestChosenAt = 0L
    return OLDEST_SORT
}

// A view of the same class and look as [view], with copies of its children. Children keep their
// ids, so a ConstraintLayout row still finds the views its constraints name.
private fun copy(view: View): View? {
    val copy =
        runCatching { view.javaClass.getConstructor(Context::class.java).newInstance(view.context) }
            .getOrNull() ?: return null

    copy.id = view.id
    view.layoutParams?.let { copy.layoutParams = copyParams(it) }
    copy.setPaddingRelative(view.paddingStart, view.paddingTop, view.paddingEnd, view.paddingBottom)
    copy.background = view.background?.constantState?.newDrawable(view.resources)
    copy.alpha = view.alpha
    copy.visibility = view.visibility
    copy.minimumHeight = view.minimumHeight
    copy.isClickable = view.isClickable

    if (view is TextView && copy is TextView) {
        copy.gravity = view.gravity
        copy.setTextSize(TypedValue.COMPLEX_UNIT_PX, view.textSize)
        copy.setTextColor(view.textColors)
        copy.typeface = view.typeface
        copy.includeFontPadding = view.includeFontPadding
        copy.text = view.text
    }

    if (view is ImageView && copy is ImageView) {
        copy.scaleType = view.scaleType
        copy.setImageDrawable(view.drawable?.constantState?.newDrawable(view.resources)?.mutate())
        copy.imageTintList = view.imageTintList
        copy.colorFilter = view.colorFilter
    }

    if (view is ViewGroup && copy is ViewGroup) {
        for (index in 0 until view.childCount) copy(view.getChildAt(index))?.let(copy::addView)
    }

    return copy
}

// Layout params of the same class, through its copy constructor, as ConstraintLayout's keep their
// constraints that way.
private fun copyParams(params: ViewGroup.LayoutParams): ViewGroup.LayoutParams =
    runCatching { params.javaClass.getConstructor(params.javaClass).newInstance(params) }
        .getOrElse { ViewGroup.MarginLayoutParams(params) }

// The menu's line between rows, as a row of the list itself.
private fun copyDivider(divider: View) =
    View(divider.context).apply {
        val params = divider.layoutParams

        layoutParams =
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, params.height).apply {
                (params as? ViewGroup.MarginLayoutParams)?.let {
                    marginStart = it.marginStart
                    marginEnd = it.marginEnd
                    topMargin = it.topMargin
                    bottomMargin = it.bottomMargin
                }
            }

        background = divider.background?.constantState?.newDrawable(divider.resources)
        alpha = divider.alpha
    }

private fun ViewGroup.LayoutParams.space() =
    height + ((this as? ViewGroup.MarginLayoutParams)?.let { it.topMargin + it.bottomMargin } ?: 0)

private fun <T : View> View.find(type: Class<T>, accept: (T) -> Boolean = { true }): T? {
    if (type.isInstance(this) && accept(type.cast(this)!!)) return type.cast(this)
    if (this !is ViewGroup) return null

    for (index in 0 until childCount) getChildAt(index).find(type, accept)?.let { return it }
    return null
}
