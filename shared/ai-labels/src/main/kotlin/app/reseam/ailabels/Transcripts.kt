// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.ailabels

import android.app.Activity
import app.reseam.ailabels.settings.AiLabelsStrings
import java.util.concurrent.CompletableFuture

/** What a video's label says about its transcript, and what a tap on it does. */
class TranscriptLabel(val text: String, val onTap: (Activity) -> Unit)

/** Null while there is nothing to say about [transcript]. */
fun transcriptLabel(transcript: Post): TranscriptLabel? {
    val checks = transcriptChecks(transcript) ?: return null
    return when (val state = checks.state(transcript)) {
        null, CheckState.LookingUp -> null
        CheckState.Unasked, CheckState.Failed ->
            TranscriptLabel(AiLabelsStrings.aiLabelCheckTranscript(checks.credits(transcript))) { checks.ask(transcript) }
        is CheckState.Done ->
            TranscriptLabel(aboutTranscript(state.verdict.brief)) { activity ->
                detector?.let { showTextVerdict(activity, it, checks, transcript, state.verdict) }
            }
        else -> TranscriptLabel(aboutTranscript(state.waitingText())) {}
    }
}

/** Completes when [transcriptLabel] changes. Cancel it to stop waiting. */
fun transcriptLabelChange(transcript: Post): CompletableFuture<Unit> {
    val change = CompletableFuture<Unit>()
    val checks = transcriptChecks(transcript) ?: return change
    val before = checks.state(transcript)
    val observer = CheckObserver { if (checks.state(transcript) != before) change.complete(Unit) }
    change.whenComplete { _, _ -> CheckEvents.stopObserving(observer) }
    CheckEvents.observe(observer)
    return change
}

// A platform's own "AI" is about pictures and sound.
private fun aboutTranscript(text: String): String = AiLabelsStrings.aiLabelTranscriptVerdict(text)

private val TextVerdict.brief: String
    get() = if (label == Label.Ai && shares != null) AiLabelsStrings.aiLabelPercentAi(percent(shares.ai)) else label.text
