// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.navigation

import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.GateScope
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.reddit.RedditPatchStrings
import app.reseam.patches.reddit.core.REDDIT
import app.reseam.patches.reddit.core.ignoringSwipes
import app.reseam.patches.reddit.core.modifier
import app.reseam.patches.reddit.core.redditSettings
import app.reseam.reddit.settings.RedditSettings
import app.reseam.reddit.settings.RedditStrings

private const val SCREEN_PAGER = "com.reddit.screen.widget.ScreenPager"
private const val NAV_STACK_PAGER = "com.reddit.navstack.features.PdpPagerNavStackVariant"
private const val CAROUSEL_ALIGNMENT = "com.reddit.ui.compose.ds.CarouselPageAlignment"
private const val VIEW = "android.view.View"
private const val MOTION_EVENT = "android.view.MotionEvent"
private const val ACTION_CANCEL = 3

// The carousel's parameters.
private const val MODIFIER = 1
private const val USER_SCROLL_ENABLED = 13

val disableSwiping = patch(RedditPatchStrings.disableSwiping) {
    description(RedditPatchStrings.disableSwipingDescription)
    compatibleWith(REDDIT)
    settings(
        redditSettings,
        section(RedditStrings.sectionNavigation, RedditSettings.disablePostSwipes, RedditSettings.disableGallerySwipes),
    )

    execute {
        val postPager = resources.id("id", "fragment_pager")?.toInt() ?: error("id/fragment_pager missing")
        gate(RedditSettings.disablePostSwipes) {
            // Reddit is testing a second post pager.
            klass(NAV_STACK_PAGER).method("isNavStackPagerEnabled").alwaysReturn(false)
            // The pager only gets touches once it has taken a swipe from the post. A cancelled swipe returns to the post.
            klass(SCREEN_PAGER).method("onTouchEvent").before {
                whenEqual(thisObject.callVirtual(VIEW, "getId", "()I"), int(postPager)) {
                    param(0).callVirtual(MOTION_EVENT, "setAction", "(I)V", int(ACTION_CANCEL))
                }
            }
        }
        gate(RedditSettings.disableGallerySwipes) {
            withoutSwiping(feedGallery)
            withoutSwiping(postGallery)
        }
    }
}

/**
 * A gallery leaves the carousel's userScrollEnabled at its default, true: it passes false and sets the parameter's bit in
 * the defaults mask, the last argument. Clearing the bit makes the carousel use the false.
 */
private fun GateScope.withoutSwiping(gallery: MethodTarget) {
    gallery.point { calls(carousel) }
        .captureArgumentAs("modifier", MODIFIER, modifier)
        .captureArgumentAs("defaults", carousel.parameterTypes.lastIndex, Type.Int)
        .before {
            capture("modifier").assign(ignoringSwipes(capture("modifier")))
            capture("defaults").assign(capture("defaults") - int(1 shl USER_SCROLL_ENABLED))
        }
}

private val feedGallery = method("feedGallery") { strings("_image_gallery_carousel") }
private val carousel = feedGallery.point { invokeStatic { hasParam(CAROUSEL_ALIGNMENT) } }.callee("carousel")
private val postGallery = method("postGallery") {
    inClass(klass(method("postGalleryItem") { strings("post_media_gallery_item") }.owner))
    calls(carousel)
}
