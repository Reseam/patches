// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.media.download

import app.reseam.instagram.download.bindings.FeedMenuOption
import app.reseam.patch.CodeScope
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patches.instagram.core.MEDIA_OPTION
import app.reseam.patches.instagram.internal.InstagramMediaGraph

internal fun CodeScope.addFeedMenuRow(name: String, labelId: Int, label: ValueRef) {
    val option = enumValue(MEDIA_OPTION, name)
    val rows = paramOfType(Type.ArrayList)
    whenFalse(FeedMenuOption.hasOption(rows, option)) {
        call(InstagramMediaGraph.feedMenuAddItem, option, param(2), param(3), rows, int(labelId))
    }
    FeedMenuOption.labelOption(rows, option, label)
}

internal fun CodeScope.allowFeedMenuRow(name: String) = returnValue(FeedMenuOption.withOption(result, enumValue(MEDIA_OPTION, name)))
