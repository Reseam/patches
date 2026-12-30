// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("ExactCounts")

package app.reseam.x.postmetrics

import android.content.res.Resources
import android.util.TypedValue
import app.reseam.runtime.Export
import app.reseam.x.actionbar.entryAction
import app.reseam.x.actionbar.entryCount
import java.text.NumberFormat

private const val DIGIT_WIDTH_SP = 6.5f

@Export external fun newState(value: Any): Any

@Export external fun stateValue(state: Any): Any

@Export external fun setStateValue(state: Any, value: Any)

@Export external fun buttonCounts(button: Any): Any?

@Export fun exactCount(count: Long): String = NumberFormat.getIntegerInstance().format(count)

@Export
fun countText(action: Any, count: Long?, text: String?): String? =
    if (text != null && count != null && showsExact(action as Enum<*>)) exactCount(count) else text

@Export
fun countTexts(entries: List<Any>, texts: List<String?>): List<String?> {
    val exact = entries.zip(texts) { entry, text -> countText(entryAction(entry), entryCount(entry), text) }
    return if (exact == texts) texts else CountTexts(exact, texts)
}

@Export
fun fit(buttons: List<Any>, visible: Set<Any>, widths: List<Int>, gap: Int, width: Int) {
    if (visible.size == buttons.size) return
    val counts = buttons.firstNotNullOfOrNull(::buttonCounts) as? CountTexts ?: return
    counts.shorten(widths.sum() + gap * (widths.size - 1) - width)
}

private fun showsExact(action: Enum<*>): Boolean = metricOf(action)?.exact?.value == true

/**
 * The counts of one action bar: exact, except for those the bar has no room for. The layout finds that out after the
 * buttons are composed, so which ones are short is a Compose state, and a change draws the bar again.
 */
private class CountTexts(private val exact: List<String?>, private val short: List<String?>) : java.util.AbstractList<String?>() {
    private val shortened = newState(emptySet<Int>())

    override val size: Int get() = exact.size

    override fun get(index: Int): String? = if (index in shortened()) short[index] else exact[index]

    fun shorten(excess: Int) {
        val digitWidth = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, DIGIT_WIDTH_SP, Resources.getSystem().displayMetrics)
        val candidates = exact.indices.filter { it !in shortened() && exact[it] != short[it] }.sortedByDescending { exact[it]!!.length }
        var freed = 0f
        val more = candidates.takeWhile { index ->
            (freed <= maxOf(excess, 0)).also { freed += (exact[index]!!.length - short[index]!!.length) * digitWidth }
        }
        if (more.isNotEmpty()) setStateValue(shortened, shortened() + more)
    }

    @Suppress("UNCHECKED_CAST")
    private fun shortened(): Set<Int> = stateValue(shortened) as Set<Int>
}
