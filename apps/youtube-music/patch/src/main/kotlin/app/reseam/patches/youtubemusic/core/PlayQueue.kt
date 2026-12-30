// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubemusic.core

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

internal val queueContents = klass("queueContents") { strings("Attempted to move a queue item to a negative position.") }

// Announces the entry that plays when it is another one.
internal val queueChanged = method("queueChanged") {
    inClass(queueContents)
    paramCount(1)
    returns(Type.Void)
    calls { owner("java.util.Set"); name("iterator") }
    custom { parameterTypes.single() != Type.Int }
}
