// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.settings

import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.Vector
import app.reseam.patch.settings.choice
import app.reseam.patch.settings.text

object TranslationSettings : SettingsGroup(XStrings, X_KEYS) {
    val postTranslator by
        choice(
            default = "grok",
            choices =
                listOf(
                    Choice("none", XStrings.postTranslatorNone),
                    Choice("grok", XStrings.postTranslatorGrok),
                    Choice("reseam", XStrings.postTranslatorReseam),
                    Choice("google", XStrings.postTranslatorGoogle),
                    Choice("ai", XStrings.postTranslatorAi),
                    Choice("deepl", XStrings.postTranslatorDeepl),
                    Choice("libretranslate", XStrings.postTranslatorLibretranslate),
                ),
            icon = Vector.lucide("languages"),
        )
    val aiTranslatorModel by text(default = "openrouter/auto", icon = Vector.lucide("brain"))
    val aiTranslatorKey by text(default = "", icon = Vector.lucide("key-round"), showValue = false)
    val aiTranslatorAddress by text(default = "https://openrouter.ai/api/v1", icon = Vector.lucide("link"))
    val deeplKey by text(default = "", icon = Vector.lucide("key-round"), showValue = false)
    val libreTranslateAddress by text(default = "https://libretranslate.com", icon = Vector.lucide("link"))
    val libreTranslateKey by text(default = "", icon = Vector.lucide("key-round"), showValue = false)
    val translationLanguage by text(default = "", icon = Vector.lucide("globe"))
}
