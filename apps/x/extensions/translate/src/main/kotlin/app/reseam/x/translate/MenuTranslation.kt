// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.translate

import android.widget.LinearLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.bundle.postToMainThread
import app.reseam.bundle.resumedActivity
import app.reseam.translate.TranslationKey
import java.util.Locale
import java.util.WeakHashMap
import kotlin.concurrent.thread

private const val WAIT_MS = 20_000L

/** Translate in a post's options sheet, with the translator chosen in settings. */
internal object MenuTranslation {
    private class Sheet(val postId: String) {
        var firstOption: Any? = null
        var offersTranslate = false
    }

    // Keyed by X's options state, which lives as long as the sheet can show.
    private val sheets = WeakHashMap<Any, Sheet>()

    @Synchronized
    fun remember(options: Any, postId: String) {
        if (sheets[options]?.postId != postId) sheets[options] = Sheet(postId)
    }

    /** Whether the Translate row goes before [option]: before the sheet's first option, decided once per sheet. */
    @Synchronized
    fun goesBefore(options: Any, option: Any): Boolean {
        val sheet = sheets[options] ?: return false
        if (sheet.firstOption == null) {
            sheet.firstOption = option
            sheet.offersTranslate = Translator.selected.service != null && SeenPosts[sheet.postId] != null
        }
        return sheet.offersTranslate && sheet.firstOption == option
    }

    fun open(options: Any, translatingId: Int, failedId: Int, translatedFromId: Int) {
        val activity = resumedActivity() ?: return
        val post = synchronized(this) { sheets[options] }?.let { SeenPosts[it.postId] } ?: return
        val translator = Translator.selected
        val service = translator.service?.invoke() ?: return
        val ui = ReseamPatches.bundle().ui(activity)
        val result = ui.text(activity.getString(translatingId), ui.type.bodyLarge, ui.colors.onSurface)
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(ui.text(post.text, ui.type.bodyMedium, ui.colors.onSurfaceVariant))
            addView(result.apply { setPadding(0, ui.px(16f), 0, 0) })
        }
        val source = Locale.forLanguageTag(post.language).displayLanguage
        ui.dialog().title(activity.getString(translatedFromId, source)).view(content).dismissAction(activity.getString(android.R.string.ok)).show()
        thread(name = "Reseam-MenuTranslation") {
            val target = targetLanguage(Locale.getDefault())
            val translation = service.languages()?.takeIf { post.language in it && target in it }?.let {
                val key = TranslationKey(post.language, target, post.text)
                Translations.get(translator, setOf(key), WAIT_MS)[key]
            }
            postToMainThread { result.text = translation ?: activity.getString(failedId) }
        }
    }
}
