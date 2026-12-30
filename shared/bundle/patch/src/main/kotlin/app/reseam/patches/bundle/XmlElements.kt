// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.bundle

import app.reseam.patch.XmlElement

/** The element itself and everything inside it. */
fun XmlElement.descendants(): Sequence<XmlElement> = sequenceOf(this) + children.asSequence().flatMap { it.descendants() }
