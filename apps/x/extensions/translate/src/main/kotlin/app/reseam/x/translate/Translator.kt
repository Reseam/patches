// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.translate

import app.reseam.translate.ChatModelTranslate
import app.reseam.translate.DeepLTranslate
import app.reseam.translate.GoogleTranslate
import app.reseam.translate.LibreTranslate
import app.reseam.translate.ReseamTranslate
import app.reseam.translate.TranslationService
import app.reseam.translate.engineLanguage
import app.reseam.x.settings.TranslationSettings
import java.util.Locale

/** Who translates posts, as chosen in settings. Grok and None leave posts to X. */
internal enum class Translator(val key: String, val service: (() -> TranslationService)?) {
    None("none", null),
    Grok("grok", null),
    Reseam("reseam", { ReseamTranslate }),
    Google("google", { GoogleTranslate }),
    Ai("ai", { TranslationSettings.run { ChatModelTranslate(aiTranslatorAddress.value, aiTranslatorKey.value, aiTranslatorModel.value) } }),
    DeepL("deepl", { DeepLTranslate(TranslationSettings.deeplKey.value) }),
    Libre("libretranslate", { TranslationSettings.run { LibreTranslate(libreTranslateAddress.value, libreTranslateKey.value) } }),
    ;

    companion object {
        val selected: Translator
            get() = entries.first { it.key == TranslationSettings.postTranslator.value }
    }
}

/** The language posts are translated into: the one set in settings, else [fallback]. */
internal fun targetLanguage(fallback: Locale): String =
    engineLanguage(TranslationSettings.translationLanguage.value.trim().takeIf { it.isNotEmpty() }?.let(Locale::forLanguageTag) ?: fallback)
