// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PeoplePicker")

package app.reseam.instagram.pinned

import android.app.Activity
import android.app.Dialog
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.ScrollView
import app.reseam.bundle.ReseamPatches
import app.reseam.instagram.refs.accountId
import app.reseam.instagram.refs.sessionOf
import app.reseam.instagram.settings.InstagramStrings
import app.reseam.runtime.Export
import app.reseam.runtime.ui.ListItem

internal const val EDGE_DP = 16f

@Export
fun choose(activity: Activity) {
    val session = sessionOf(activity)
    if (session == null) {
        ReseamPatches.bundle().ui(activity).dialog()
            .title(InstagramStrings.pinPeople)
            .message(InstagramStrings.pinPeopleLoggedOut)
            .dismissAction(InstagramStrings.close)
            .show()
        return
    }
    PickerScreen(activity, session).show()
}

// The runtime's list screen filters rows it already has, so it can't show what a server search finds.
private class PickerScreen(private val activity: Activity, private val session: Any) {
    private val ui = ReseamPatches.bundle().ui(activity)
    private val account = accountId(session)
    private val suggested = suggestions(session)
    private val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val rows = PersonRows(ui)
    private var query = ""
    private val search = openSearch(activity, session, SearchListener { render() })

    fun show() {
        val dialog = Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar)
        val edge = ui.px(EDGE_DP)
        val field = ui.searchBar(InstagramStrings.searchPeople).apply {
            onQueryChange {
                query = it.trim()
                setQuery(search, query)
                render()
            }
        }
        val page = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(ui.colors.surface)
            addView(ui.topBar(InstagramStrings.pinPeople) { dialog.dismiss() }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(field, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(edge, 0, edge, 0) })
            addView(
                ScrollView(activity).apply {
                    setPadding(edge, 0, edge, edge)
                    clipToPadding = false
                    addView(list)
                },
                LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f),
            )
        }
        dialog.setContentView(page)
        render()
        dialog.show()
    }

    private fun render() {
        list.removeAllViews()
        val found = if (query.isEmpty()) suggested else people(search)
        PinnedPeople.renew(account, found.map { it.person })
        val pinned = PinnedPeople.of(account)
        section(InstagramStrings.pinnedCount(pinned.size, PinnedPeople.LIMIT), pinnedRows(pinned))
        when {
            found.isNotEmpty() -> section(if (query.isEmpty()) InstagramStrings.suggestedPeople else InstagramStrings.searchResults, foundRows(found, pinned))
            query.isEmpty() -> message(InstagramStrings.searchToPin)
            loading(search) -> message(InstagramStrings.searchingPeople)
            !loaded(search) -> message(InstagramStrings.searchFailed)
            else -> message(InstagramStrings.nobodyFound)
        }
    }

    private fun pinnedRows(pinned: List<PinnedPerson>) =
        pinned.mapIndexed { index, person ->
            val moveUp = { save(pinned.moveUp(index)) }
            rows.pinned(person, moveUp.takeIf { index > 0 }, unpin = { save(pinned - person) })
        }

    private fun foundRows(found: List<FoundPerson>, pinned: List<PinnedPerson>): List<ListItem> {
        val pinnedIds = pinned.map { it.id }
        return found.filter { it.person.id !in pinnedIds }
            .map { rows.found(it, enabled = pinned.size < PinnedPeople.LIMIT, pin = { save(pinned + it.person) }) }
    }

    private fun section(label: String, rows: List<ListItem>) {
        if (rows.isEmpty()) return
        list.addView(ui.sectionLabel(label))
        list.addView(ui.itemGroup().also { rows.forEach(it::add) })
    }

    private fun message(text: String) {
        list.addView(ui.sectionLabel(text))
    }

    private fun save(people: List<PinnedPerson>) {
        PinnedPeople.save(account, people)
        render()
    }
}

private fun List<PinnedPerson>.moveUp(index: Int) = toMutableList().apply { add(index - 1, removeAt(index)) }
