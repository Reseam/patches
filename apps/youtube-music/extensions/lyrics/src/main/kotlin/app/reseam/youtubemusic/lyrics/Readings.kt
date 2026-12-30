// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.youtubemusic.lyrics

import android.icu.text.Transliterator
import android.os.Build
import android.util.LruCache
import app.reseam.bundle.Logger
import app.reseam.translate.ChatModelTranslate
import app.reseam.translate.GoogleTranslate
import app.reseam.translate.ReseamTranslate
import app.reseam.translate.TranslationKey
import app.reseam.translate.TranslationService
import app.reseam.translate.detectLanguage
import app.reseam.translate.requests
import app.reseam.translate.targetLanguage
import app.reseam.translate.translate
import app.reseam.youtube.core.YouTubeContext
import app.reseam.youtubemusic.settings.LyricsSettings
import java.io.IOException
import java.util.Locale
import org.json.JSONException

private const val REMEMBERED_SONGS = 20
private const val TO_LATIN = "Any-Latin"

private enum class Translator(val key: String, val service: () -> TranslationService) {
    Reseam("reseam", { ReseamTranslate }),
    Google("google", { GoogleTranslate }),
    Ai("ai", { LyricsSettings.run { ChatModelTranslate(aiTranslatorAddress.value, aiTranslatorKey.value, aiTranslatorModel.value) } }),
    ;

    companion object {
        val selected: Translator?
            get() = entries.firstOrNull { it.key == LyricsSettings.lyricsTranslator.value }
    }
}

/** What stands below each line of lyrics: how it is pronounced and what it means. */
internal object Readings {
    private val translations = LruCache<Triple<String, String, List<String>>, Map<String, String>>(REMEMBERED_SONGS)

    val isEnabled: Boolean
        get() = Translator.selected != null || LyricsSettings.romanizeLyrics.value

    @Volatile private var readings = emptyMap<String, String>()
    @Volatile private var translatedLines = emptySet<String>()

    /** Gets the readings of [lines]. Blocks until the translation arrives, and leaves it out when it fails. */
    fun prepare(lines: List<String>) {
        val languages = languages(lines)
        val romanized = if (LyricsSettings.romanizeLyrics.value) romanized(languages) else emptyMap()
        val translated = Translator.selected?.let { translated(languages, it) }.orEmpty()
        readings = lines.associateWith { line -> listOfNotNull(line, romanized[line], translated[line]).distinct().joinToString("\n") }
        translatedLines = translated.keys
    }

    /** The [line] with its readings below it, as far as they were prepared. */
    fun below(line: String): String = readings[line] ?: line

    fun isTranslated(line: String): Boolean = line in translatedLines

    // Songs often mix English with a language in another script.
    private fun languages(lines: List<String>): Map<String, String?> =
        lines.groupBy(::isLatin).values
            .flatMap { group ->
                val language = YouTubeContext.applicationContext.detectLanguage(group.joinToString("\n"))
                group.map { it to language }
            }
            .toMap()

    private fun isLatin(line: String): Boolean =
        line.none { it.isLetter() && Character.UnicodeScript.of(it.code) != Character.UnicodeScript.LATIN }

    // Japanese is left out: its kanji would get their Chinese reading.
    private fun romanized(languages: Map<String, String?>): Map<String, String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyMap()
        val toLatin = Transliterator.getInstance(TO_LATIN)
        return languages.filter { (line, language) -> !isLatin(line) && language != "ja" }.keys.associateWith(toLatin::transliterate)
    }

    private fun translated(languages: Map<String, String?>, translator: Translator): Map<String, String> {
        val to = targetLanguage(LyricsSettings.lyricsLanguage.value, Locale.getDefault())
        val service = translator.service()
        val key = Triple(translator.key, to, languages.keys.toList())
        translations.get(key)?.let { return it }
        val supported = service.languages().orEmpty()
        if (to !in supported) return emptyMap()
        return try {
            val keys =
                languages.filter { (line, from) -> from != to && from in supported && line.any(Char::isLetter) }
                    .map { (line, from) -> TranslationKey(checkNotNull(from), to, line) }
            service.requests(keys).flatMap { service.translate(it).entries }.associate { (line, text) -> line.text to text }.also { translations.put(key, it) }
        } catch (e: IOException) {
            Logger.warn(e) { "Could not translate lyrics" }
            emptyMap()
        } catch (e: JSONException) {
            Logger.warn(e) { "Could not read translated lyrics" }
            emptyMap()
        }
    }
}
