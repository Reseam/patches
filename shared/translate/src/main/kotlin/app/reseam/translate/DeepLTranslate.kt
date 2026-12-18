// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.translate

import app.reseam.bundle.objects
import app.reseam.bundle.send
import java.net.HttpURLConnection
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** DeepL's API, paid for with the user's [key]. Free keys end in `:fx` and have their own host. */
class DeepLTranslate(private val key: String) : TranslationService {
    override val name = "DeepL"
    override val maxTexts = 50
    override val maxBytes = 64_000

    private val api = if (key.trim().endsWith(":fx")) "https://api-free.deepl.com/v2" else "https://api.deepl.com/v2"

    // DeepL names regional variants for these targets; sources go by the language alone.
    private val targetCodes = mapOf("en" to "EN-US", "pt" to "PT-BR", "zh-Hans" to "ZH-HANS", "zh-Hant" to "ZH-HANT")

    private val languageList = LanguageList(name) {
        val sources = codes("source").map { it.lowercase(Locale.ROOT) }.toSet()
        val targets = codes("target").map(::engineCode).toSet()
        targets.filterTo(mutableSetOf()) { it.substringBefore('-') in sources }
    }

    override fun languages() = languageList.get()

    override fun translate(from: String, to: String, texts: List<String>): List<String> {
        val request = JSONObject()
            .put("text", JSONArray(texts))
            .put("source_lang", from.substringBefore('-').uppercase(Locale.ROOT))
            .put("target_lang", targetCodes[to] ?: to.uppercase(Locale.ROOT))
        val response = fetch("$api/translate") {
            authorize()
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            send(request.toString().toByteArray())
        }
        return JSONObject(response).getJSONArray("translations").objects().map { it.getString("text") }
    }

    private fun codes(type: String): List<String> =
        JSONArray(fetch("$api/languages?type=$type") { authorize() }).objects().map { it.getString("language") }

    private fun engineCode(code: String): String =
        targetCodes.entries.firstOrNull { it.value == code }?.key ?: code.substringBefore('-').lowercase(Locale.ROOT)

    private fun HttpURLConnection.authorize() = setRequestProperty("Authorization", "DeepL-Auth-Key ${key.trim()}")
}
