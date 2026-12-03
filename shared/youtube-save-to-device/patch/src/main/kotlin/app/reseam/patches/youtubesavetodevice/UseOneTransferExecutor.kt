// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtubesavetodevice

import app.reseam.patch.PatchRuntime
import app.reseam.patch.classTarget
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.replace
import app.reseam.youtube.savetodevice.bindings.TransferExecutors

/**
 * Makes the app create its transfer executor on one thread at a time. Two threads can each create one, and the idle one
 * then closes the one that downloads, so the download is never reported complete.
 */
fun PatchRuntime.useOneTransferExecutor() {
    val original = methodTarget("original transfer executor getter") { transferExecutorGetter.method.clone("reseam_transferExecutor") }
    TransferExecutors.transferExecutor.implement {
        returnValue(param(0).cast(original.owner).call(original))
    }
    transferExecutorGetter.replace {
        returnValue(TransferExecutors.oneTransferExecutor(thisObject).cast(transferExecutorGetter.returnType))
    }
}

private val transferExecutorQuit = method("transfer executor quit") { strings("[Offline] wifiLock held in quit") }

private val transferExecutor = classTarget("transfer executor") {
    bytecode.findClass(transferExecutorQuit.owner) ?: error("The transfer executor class is missing")
}

private val transferExecutorConstructor = method("transfer executor constructor") {
    inClass(transferExecutor)
    name("<init>")
}

private val transferExecutorGetter = method("transfer executor getter") {
    calls(transferExecutorConstructor)
    params()
}
