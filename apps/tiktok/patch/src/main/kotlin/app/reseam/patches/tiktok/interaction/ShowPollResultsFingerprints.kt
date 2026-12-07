// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.interaction

import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method

// Results show once the poll has closed or the user has picked an option.
internal val pollShowsResults =
    method("showsResults") {
        inClass(klass("com.ss.android.ugc.aweme.commentv2.commentlist.powercell.PollCell"))
        accesses {
            owner("com.ss.android.ugc.aweme.comment.model.PollInfo")
            name("userPollOption")
        }
        returns(Type.Boolean)
    }
