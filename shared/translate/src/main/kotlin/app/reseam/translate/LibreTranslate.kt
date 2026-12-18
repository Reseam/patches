// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.translate

import app.reseam.bundle.objects
import app.reseam.bundle.send
import app.reseam.bundle.strings
import org.json.JSONArray
import org.json.JSONObject

/** A LibreTranslate server at [address], such as a self-hosted one, with the [key] it may ask for. */
class LibreTranslate(address: String, private val key: String) : TranslationService {
    override val name = "LibreTranslate"
    override val maxTexts = 20
    override val maxBytes = 10_000

    private val api = address.trim().trimEnd('/')

    // LibreTranslate's codes for Chinese.
    private val libreCodes = mapOf("zh-Hans" to "zh", "zh-Hant" to "zt")
    private val engineCodes = libreCodes.entries.associate { (engine, libre) -> libre to engine }

    private val languageList = LanguageList(name) {
        JSONArray(fetch("$api/languages")).objects().mapTo(mutableSetOf()) { engineCodes[it.getString("code")] ?: it.getString("code") }
    }

    override fun languages() = languageList.get()

    override fun translate(from: String, to: String, texts: List<String>): List<String> {
        val request = JSONObject()
            .put("q", JSONArray(texts))
            .put("source", libreCodes[from] ?: from)
            .put("target", libreCodes[to] ?: to)
            .put("format", "text")
        if (key.isNotBlank()) request.put("api_key", key.trim())
        val response = fetch("$api/translate") {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            send(request.toString().toByteArray())
        }
        return JSONObject(response).getJSONArray("translatedText").strings()
    }
}
