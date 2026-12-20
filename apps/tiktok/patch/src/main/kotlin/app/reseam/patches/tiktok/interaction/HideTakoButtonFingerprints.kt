// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

// The Tako trigger decides, for each video, whether the button above the author's picture is
// loaded into the column of buttons on the right; false leaves it out and the column closes up.
internal val takoSlotShown =
    method("TakoTriggerShown") {
        inClass(klass("com.ss.android.ugc.aweme.feed.assem.tikbot.TakoTrigger"))
        params("com.ss.android.ugc.aweme.feed.model.VideoItemParams")
        returns(Type.Boolean)
    }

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
