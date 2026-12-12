// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.phoenix.features

import app.reseam.bundle.identifier
import app.reseam.discord.phoenix.bridge.application
import app.reseam.discord.phoenix.ui.Copy
import app.reseam.discord.phoenix.ui.View
import app.reseam.discord.phoenix.ui.ViewProps
import app.reseam.discord.phoenix.ui.Views
import app.reseam.discord.phoenix.ui.accessibilityActions
import app.reseam.discord.phoenix.ui.accessibilityId
import app.reseam.discord.phoenix.ui.accessibilityLabel
import app.reseam.discord.phoenix.ui.copy
import app.reseam.discord.phoenix.ui.height
import app.reseam.discord.phoenix.ui.page
import app.reseam.discord.phoenix.ui.src
import app.reseam.discord.phoenix.ui.tint
import app.reseam.discord.phoenix.ui.uri
import app.reseam.discord.phoenix.ui.view
import app.reseam.discord.phoenix.ui.width
import app.reseam.discord.settings.DiscordStrings

private const val FAVORITE = "reseam.favorite-media"
private val VIEWER_HEADER = view { accessibilityId("viewer-header") }
private val VIEWER_MENU = view { child(view { child(icon("ic_mana_more_vertical")) }); within(VIEWER_HEADER) }
private val VIEWER_ACTIONS = view { child(VIEWER_MENU) }
private val VIEWER_PAGES = view { kind("hscroll"); within(view { kind("modal"); contains(VIEWER_HEADER) }) }

// A star after the media viewer's menu: the image or video shown joins the GIF favorites, the way Discord's
// own star adds a GIF on its other client.
internal object FavoriteMedia {
    private val favoriteTint by lazy { application.getColor(application.identifier("yellow_300", "color")).toLong() }

    init {
        Views.append(VIEWER_ACTIONS) { actions -> shown()?.let { gif -> FavoriteGifs.contains(gif.url)?.let { star(actions, it) } } }
        Views.on(view { accessibilityId(FAVORITE) }, "press") { _, _ ->
            shown()?.let(FavoriteGifs::toggle)
            false
        }
    }

    private fun shown(): FavoriteGif? {
        val pages = Views.all(VIEWER_PAGES).firstOrNull() ?: return null
        val page = pages.children.getOrNull(pages.page?.index ?: 0) ?: return null
        page.find(VIDEO)?.let { video -> return video.src?.let { gif(it, GifFormat.VIDEO, video) } }
        return page.find(IMAGE)?.let { image -> image.uri?.let { gif(it, GifFormat.IMAGE, image) } }
    }

    // The media's size as the viewer lays it out, from the nearest view that sets both.
    private fun gif(url: String, format: GifFormat, media: View): FavoriteGif {
        val sized = generateSequence(media) { it.parent }.first { it.width is ViewProps.FloatOrString.Float && it.height is ViewProps.FloatOrString.Float }
        return FavoriteGif(url, format, sized.width.points, sized.height.points)
    }

    private val ViewProps.FloatOrString?.points get() = (this as ViewProps.FloatOrString.Float).value.toInt()

    private fun star(actions: View, favorite: Boolean): Copy {
        val menu = actions.find(VIEWER_MENU)!!
        val label = if (favorite) DiscordStrings.removeFromFavorites else DiscordStrings.addToFavorites
        return copy(menu) {
            edit(menu) {
                accessibilityId = FAVORITE
                accessibilityLabel = label
                accessibilityActions = emptyList()
            }
            edit(IMAGE) {
                uri = iconUri(if (favorite) "ic_mana_star" else "ic_mana_star_outline")
                if (favorite) tint = favoriteTint
            }
        }
    }
}
