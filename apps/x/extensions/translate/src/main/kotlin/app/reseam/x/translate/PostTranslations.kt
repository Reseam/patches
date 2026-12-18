// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PostTranslations")

package app.reseam.x.translate

import android.app.Application
import app.reseam.bundle.trackResumedActivity
import app.reseam.runtime.Export
import app.reseam.x.api.register
import app.reseam.x.featureswitches.disableWhile
import app.reseam.x.posts.postId
import app.reseam.x.settings.XStrings
import java.util.Locale

private val GROK_TRANSLATION_SWITCHES =
    listOf(
        "grok_translations_post_auto_translation_is_enabled",
        "grok_translations_community_note_translation_is_enabled",
        "grok_translations_community_note_auto_translation_is_enabled",
        "grok_translations_bio_translation_is_enabled",
        "grok_translations_notification_auto_translation_is_enabled",
        "grok_translations_poll_translation_is_enabled",
    )

@Export
fun init(application: Application) {
    trackResumedActivity(application)
    GROK_TRANSLATION_SWITCHES.forEach { key -> disableWhile(key) { Translator.selected == Translator.None } }
    register(PostTranslator)
    register(TranslateButton)
}

/** Why [tag] can't be a translation language, or null when it can. */
@Export
fun languageProblem(tag: String): String? =
    XStrings.translationLanguageUnknown.takeIf { tag.isNotBlank() && Locale.forLanguageTag(tag.trim()).displayLanguage.isEmpty() }

/** Remembers which post an options sheet is for. */
@Export fun rememberOptions(options: Any, post: Any) = MenuTranslation.remember(options, postId(post).toString())

@Export fun translatesBefore(options: Any, option: Any): Boolean = MenuTranslation.goesBefore(options, option)

/** Opens the translation of the post an options sheet is for, with X's own strings by id. */
@Export
fun openTranslation(options: Any, translatingId: Int, failedId: Int, translatedFromId: Int) =
    MenuTranslation.open(options, translatingId, failedId, translatedFromId)
