// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtube.litho

/**
 * What a thread renders. [arrived] drops what the render keeps of the data it did without, and [again] renders once
 * more. Renders that share a [target] render together.
 */
internal class Render(val target: Any, val arrived: () -> Unit, val again: () -> Unit)
