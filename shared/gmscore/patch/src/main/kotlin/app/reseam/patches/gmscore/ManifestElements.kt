// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.gmscore

import app.reseam.patch.ExtClass
import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement
import app.reseam.patch.className

internal fun XmlDocument.application(): XmlElement =
    findByTag("application").firstOrNull() ?: error("manifest has no <application> element")

internal fun XmlDocument.queryPackage(name: String) {
    val queries = findByTag("queries").firstOrNull() ?: createElement("queries").also { root.appendChild(it) }
    queries.appendChild(createElement("package").apply { this["android:name"] = name })
}

internal fun XmlDocument.component(tag: String, extension: ExtClass, exported: Boolean = false, block: XmlElement.() -> Unit = {}) =
    application().appendChild(
        createElement(tag).apply {
            this["android:name"] = className(extension.descriptor)
            this["android:exported"] = exported.toString()
            block()
        },
    )
