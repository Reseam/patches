// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.compose

import app.reseam.runtime.Export

/** Draws a profile's bio as X does, for a container that makes it selectable. The patch emits the body. */
@Export
class BioText(
    @JvmField val modifier: Any?,
    @JvmField val text: String?,
    @JvmField val links: List<Any?>?,
    @JvmField val onClick: ((Any?) -> Any?)?,
) : (Any?, Any?) -> Unit? {
    @Export override external fun invoke(composer: Any?, changed: Any?): Unit?
}
