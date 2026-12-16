// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.core

import app.reseam.patch.Type
import app.reseam.patch.className
import app.reseam.patch.dex.returnType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.gate
import app.reseam.reddit.feed.bindings.FeedElements

/** Draws the feed section whose toString starts with [label]. */
fun feedSectionContent(label: String) = method("$label content") {
    inClass(klass(label) { strings(label) })
    name(sectionContent.name)
    params(*sectionContent.parameterTypes.toTypedArray())
}

/** The header of a post in a feed. */
val metadataHeaderSection = klass("metadataHeaderSection") { strings("MetadataHeaderSection(data=") }

// The one composable of the interface every feed section implements.
private val sectionContent get() =
    klass(metadataHeaderSection.classDef.interfaces.single()).classDef.virtualMethods.single { it.returnType == Type.Void }

/** Maps one cell group to its feed element, or to null when that fails: a short wrapper, quicker to patch than the mapping. */
val cellGroupMapper = method("cellGroupMapper") {
    calls(method("mapCellGroup") { strings("Error parsing cell group ") })
}

fun feedElementClassNames(labels: List<String>) = labels.joinToString(",") { className(klass(it) { strings(it) }.descriptor) }

// The mapper already returns null for empty cell groups, so its callers skip null.
fun hideFeedElements(setting: ToggleSetting, labels: List<String>) {
    val classNames = feedElementClassNames(labels)
    gate(setting) {
        cellGroupMapper.after {
            whenTrue(FeedElements.isAny(result, string(classNames))) { returnNull() }
        }
    }
}
