// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("FeatureSwitchList")

package app.reseam.x.featureswitches

import android.app.Activity
import android.widget.LinearLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.postToMainThread
import app.reseam.runtime.Export
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.ListScreen
import app.reseam.runtime.ui.TextField
import app.reseam.runtime.ui.Ui
import app.reseam.x.settings.XStrings
import kotlin.concurrent.thread

@Export
fun open(activity: Activity) {
    val ui = ReseamPatches.bundle().ui(activity)
    val screen =
        ui.listScreen(XStrings.featureSwitches, XStrings.featureSwitchesSearch)
            .group(null, listOf(ui.listItem(XStrings.featureSwitchesLoading)))
    screen.show()
    thread(name = "Reseam-FeatureSwitches") {
        val switches = loadSwitches(activity)
        postToMainThread { SwitchList(ui, screen, switches).render() }
    }
}

private class SwitchList(private val ui: Ui, private val screen: ListScreen, switches: List<FeatureSwitch>) :
    ListScreen.Rows<FeatureSwitch> {
    private val switches = switches.toMutableList()
    private val overrides = savedOverrides().toMutableMap()
    private val addRow = ui.listItem(XStrings.featureSwitchesAdd).chevron().onClick { add() }

    /** Groups the switches, the changed ones first. Switches changed while the screen is open stay where they are. */
    fun render() {
        val (changed, rest) = switches.sortedBy { it.key }.partition { it.key in overrides }
        screen.clear()
            .group(null, listOf(addRow))
            .group(XStrings.featureSwitchesChanged, changed, this)
            .group(XStrings.featureSwitchesAll, rest, this)
    }

    override fun text(entry: FeatureSwitch): CharSequence = entry.key + "\n" + (describe(entry) ?: "")

    override fun bind(entry: FeatureSwitch, row: ListItem) {
        row.title(entry.key).supporting(describe(entry))
        if (entry.isToggle) {
            val toggle = ui.switchView().apply { isChecked = currentValue(entry).toBoolean() }
            toggle.setOnCheckedChangeListener { _, checked -> save(entry, checked.toString()) }
            row.trailing(toggle).onClick { toggle.toggle() }
        } else {
            row.onClick { edit(entry) }
        }
    }

    private fun describe(switch: FeatureSwitch): CharSequence? {
        val saved = overrides[switch.key]
        val app = switch.appValue ?: XStrings.featureSwitchSetByX
        return when {
            saved != null -> XStrings.featureSwitchChangedValue(saved, app)
            switch.isToggle -> null
            else -> app
        }
    }

    private fun edit(switch: FeatureSwitch) {
        val value = ui.textField(XStrings.featureSwitchValue).text(currentValue(switch))
        val dialog = valueDialog(value).title(switch.key)
        if (switch.key in overrides) dialog.action(XStrings.featureSwitchReset) { store(switch.key, null) }
        dialog.action(XStrings.featureSwitchSave) { save(switch, value.text.trim()) }.show()
    }

    private fun add() {
        val key = ui.textField(XStrings.featureSwitchKey)
        val value = ui.textField(XStrings.featureSwitchValue)
        valueDialog(key, value)
            .title(XStrings.featureSwitchesAdd)
            .action(XStrings.featureSwitchSave) {
                val name = key.text.trim()
                if (name.isEmpty()) return@action
                val switch =
                    switches.firstOrNull { it.key == name } ?: FeatureSwitch(name, type = null, appValue = null).also(switches::add)
                save(switch, value.text.trim())
                render()
            }
            .show()
    }

    private fun valueDialog(vararg fields: TextField) =
        ui.dialog()
            .message(XStrings.featureSwitchValueFormat)
            .view(LinearLayout(ui.context).apply {
                orientation = LinearLayout.VERTICAL
                fields.forEach(::addView)
            })
            .dismissAction(ui.context.getString(android.R.string.cancel))

    /** Saves [value] as the user's override, or drops the override when it matches X's own value. */
    private fun save(switch: FeatureSwitch, value: String) = store(switch.key, value.takeUnless { it == switch.appValue })

    private fun store(key: String, value: String?) {
        saveOverride(key, value)
        if (value == null) overrides.remove(key) else overrides[key] = value
        screen.refresh()
    }

    private fun currentValue(switch: FeatureSwitch) = overrides[switch.key] ?: switch.appValue.orEmpty()
}
