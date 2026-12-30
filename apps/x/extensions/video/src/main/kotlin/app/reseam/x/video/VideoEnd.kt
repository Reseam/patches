// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("VideoEnd")

package app.reseam.x.video

import app.reseam.runtime.Export

/** Repeats a video, but waits for the play button at each end. The patch makes it one of X's loop strategies. */
@Export
class WaitAtEnd

private val strategy = WaitAtEnd()

@Export fun waitAtEndStrategy(): Any = strategy

@Export fun waitsAtEnd(loopStrategy: Any?): Boolean = loopStrategy is WaitAtEnd
