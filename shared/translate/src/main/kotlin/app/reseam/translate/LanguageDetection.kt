// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.translate

import android.content.Context
import android.os.Build
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextLanguage

private const val MIN_CONFIDENCE = 0.5f

/**
 * The [engineLanguage] of [text] as the device's own text classifier detects it, without sending the
 * text anywhere. Null when it is unsure, and before Android 10, which has no language detection.
 * The classifier must not run on the main thread.
 */
fun Context.detectLanguage(text: String): String? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val classifier = getSystemService(TextClassificationManager::class.java).textClassifier
    val languages = classifier.detectLanguage(TextLanguage.Request.Builder(text).build())
    if (languages.localeHypothesisCount == 0) return null
    val likeliest = languages.getLocale(0)
    return engineLanguage(likeliest.toLocale()).takeIf { languages.getConfidenceScore(likeliest) >= MIN_CONFIDENCE }
}
