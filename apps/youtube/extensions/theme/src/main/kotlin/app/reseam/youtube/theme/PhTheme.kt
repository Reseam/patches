// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("PhTheme")

package app.reseam.youtube.theme

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import app.reseam.bundle.identifier
import app.reseam.runtime.Export
import app.reseam.youtube.core.YouTubeContext
import com.airbnb.lottie.LottieAnimationView
import java.util.WeakHashMap

// The brand reds Litho paints as literal colors instead of reading them from resources.
private val brandReds = intArrayOf(0xFFFF0000.toInt(), 0xFFFF0033.toInt(), 0xFFCC0000.toInt(), 0xFFE1002D.toInt())

/** The accent color a theme patch defines in place of the brand red, or null without one. */
internal val themeAccent: Int? by lazy {
    runCatching {
        val context = YouTubeContext.applicationContext
        context.identifier("reseam_theme_accent", "color").takeIf { it != 0 }?.let { context.getColor(it) }
    }.getOrNull()
}

@Export
fun getAccentColor(color: Int): Int = if (color in brandReds) themeAccent ?: color else color

// YouTube's servers send the YouTube icon the empty home feed shows from this branding folder.
private const val BRAND_ICON_PATH = "/youtube/img/branding/youtubeicon/"
private const val STARTUP_ANIMATION = "startup_animation"

/** The logo a theme patch shows in place of YouTube's, styled by [context]'s theme, or null without one. */
private fun themeLogo(context: Context): Drawable? =
    context.identifier("reseam_theme_logo", "drawable").takeIf { it != 0 }?.let(context::getDrawable)

// The empty home feed sizes its image view for YouTube's icon; the wider logo matches it at this scale.
private const val BRAND_IMAGE_SCALE = 2f

// Elements reuses image views, so a view scaled for the logo returns to its size for other images.
private val scaledViews = WeakHashMap<View, Unit>()

/** The theme's logo in place of the YouTube icon an Elements image [view] loaded from [url]. */
@Export
fun getBrandImage(original: Drawable?, url: String?, view: View?): Drawable? {
    val logo = if (url != null && BRAND_ICON_PATH in url) themeLogo(view?.context ?: YouTubeContext.applicationContext) else null
    if (view == null) return logo ?: original
    if (logo != null) {
        view.scaleX = BRAND_IMAGE_SCALE
        view.scaleY = BRAND_IMAGE_SCALE
        scaledViews[view] = Unit
    } else if (scaledViews.remove(view) != null) {
        view.scaleX = 1f
        view.scaleY = 1f
    }
    return logo ?: original
}

/**
 * Draws the theme's logo over a startup animation. The animation still plays unseen, since its end
 * dismisses the splash.
 */
internal fun showThemeSplash(view: LottieAnimationView, resourceId: Int) {
    runCatching {
        if (!view.resources.getResourceEntryName(resourceId).startsWith(STARTUP_ANIMATION)) return
        val logo = themeLogo(view.context) ?: return
        view.imageAlpha = 0
        view.foregroundGravity = Gravity.CENTER
        view.foreground = logo
    }
}
