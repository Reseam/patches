// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.bundle

import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement

/** The element itself and everything inside it. */
fun XmlElement.descendants(): Sequence<XmlElement> = sequenceOf(this) + children.asSequence().flatMap { it.descendants() }

fun XmlDocument.action(name: String): XmlElement = createElement("action").apply { this["android:name"] = name }

/** Lets the app see the installed app [name]. */
fun XmlDocument.queryPackage(name: String) {
    queries().appendChild(createElement("package").apply { this["android:name"] = name })
}

/** Lets the app see every installed app that answers [action], narrowed by what [block] adds. */
fun XmlDocument.queryAction(action: String, block: XmlElement.() -> Unit = {}) {
    queries().appendChild(
        createElement("intent").apply {
            appendChild(action(action))
            block()
        },
    )
}

private fun XmlDocument.queries(): XmlElement =
    findByTag("queries").firstOrNull() ?: createElement("queries").also { root.appendChild(it) }
