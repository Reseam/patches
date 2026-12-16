// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

// A Tako slot's trigger decides, for each video, whether the slot is loaded into the column of
// buttons on the right; false leaves it out and the column closes up.
private fun slotShown(trigger: String) =
    method("${trigger}Shown") {
        inClass(klass("com.ss.android.ugc.aweme.feed.assem.tikbot.$trigger"))
        params("com.ss.android.ugc.aweme.feed.model.VideoItemParams")
        returns(Type.Boolean)
    }

// The button above the author's picture.
internal val takoSlotShown = slotShown("TakoTrigger")

// The experiment's other placement of that button.
internal val takoRoofSlotShown = slotShown("TakoTriggerRoof")

// Picks the Tako entrance at the bottom of the column, below the sound disc; a null result leaves
// it out, as when the entrance is disabled.
internal val takoRightBottomEntrance =
    method("takoRightBottomEntrance") {
        calls {
            owner(
                "com.ss.android.ugc.aweme.tako.otherpage.feed.mainentrance.ui.TakoRightBottomFixedEntrance"
            )
            name("<init>")
        }
    }
