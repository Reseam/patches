// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.translate

import app.reseam.translate.TranslationKey
import app.reseam.x.api.ApiRequest
import app.reseam.x.api.ApiResponder
import java.util.Locale

/**
 * Answers a post's Translate button, which asks Grok for `{id, content_type, dst_lang}`. Bios and
 * other kinds of content, and posts it has no text for, still go to Grok.
 */
internal object TranslateButton : ApiResponder {
    private const val PATH = "/2/grok/translation.json"
    private const val REQUEST_WAIT_MS = 20_000L

    override val isEnabled: Boolean
        get() = Translator.selected.service != null

    override fun answers(request: ApiRequest) = request.path == PATH

    override fun respond(request: ApiRequest): String? {
        val translator = Translator.selected
        val service = translator.service?.invoke() ?: return null
        val asked = request.json ?: return null
        if (asked.optString("content_type") != "POST") return null
        val post = SeenPosts[asked.getString("id")] ?: return null
        val target = targetLanguage(Locale.forLanguageTag(asked.getString("dst_lang")))
        val languages = service.languages() ?: return null
        if (post.language !in languages || target !in languages) return null
        val key = TranslationKey(post.language, target, post.text)
        val translation = Translations.get(translator, setOf(key), REQUEST_WAIT_MS)[key] ?: return null
        return TranslationShapes.requested(translation, post.entities).toString()
    }
}
