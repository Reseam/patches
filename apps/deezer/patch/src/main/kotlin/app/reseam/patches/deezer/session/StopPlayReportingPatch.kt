// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.session

import app.reseam.patch.alwaysReturnNull
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.deezer.DeezerPatchStrings
import app.reseam.patches.deezer.core.DEEZER

val stopPlayReporting = patch(DeezerPatchStrings.stopPlayReporting) {
    description(DeezerPatchStrings.stopPlayReportingDescription)
    compatibleWith(DEEZER)

    execute {
        logListen.alwaysReturnNull()
        logBatchListen.alwaysReturnNull()
    }
}

private val logListen = method("logListen") { strings("log.listen") }

private val logBatchListen = method("logBatchListen") { strings("log.batch_listen") }
