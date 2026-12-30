// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.navigation

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.boxed
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.navigation.bindings.TranslucentBar
import app.reseam.tiktok.settings.NavigationSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val EXPLORE = "com.ss.android.ugc.aweme.explore.ui.container"
private const val CELL_ADAPTION = "com.ss.android.ugc.feed.platform.cell.component.adaption"

val translucentNavigationBar =
    patch(TikTokPatchStrings.translucentNavigationBar) {
        description(TikTokPatchStrings.translucentNavigationBarDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.Navigation,
                TikTokStrings.sectionNavigation,
                NavigationSettings.translucentNavigationBar,
            ),
        )

        execute {
            gate(NavigationSettings.translucentNavigationBar) {
                // TikTok's layout for 16:9 screens: the feed runs under the bar, and captions and
                // buttons stay above it. Stories choose for themselves.
                feedRunsUnderBar.after { whenNull(result) { returnValue(boxed(true)) } }
                // These pages take their bottom space from the feed, and would end behind the bar.
                pagesAboveBar.forEach { page ->
                    page
                        .points("spaceForBar") {
                            field {
                                owner(feedSpaceForBar.owner)
                                name(feedSpaceForBar.name)
                            }
                        }
                        .forEach {
                            captureAs("space").after { capture("space").assign(call(barHeight)) }
                        }
                }
                videoFitRules.after { returnValue(TranslucentBar.fitVideosUnderBar(result)) }
                wholeScreenCropLimit.after { returnValue(TranslucentBar.cropLimit(result)) }
                // The bar has no color over videos and the page's color everywhere else.
                barBackground.captureArgumentAs("bar", 0).before {
                    whenFalse(param(0)) {
                        TranslucentBar.show(capture("bar"))
                        returnVoid()
                    }
                }
            }
        }
    }

private val feedRunsUnderBar =
    klass("com.ss.android.ugc.feed.platform.panel.adaption.ScreenAdaptionComponent")
        .method("adaptation")
        .point("screenOverride") { invokeVirtual { name("getForceOpenBottom") } }
        .next { invokeVirtual { name("getForceOpenBottom") } }
        .callee()

private val pagesAboveBar =
    listOf(
        klass("$EXPLORE.Explore2TabFeedFragment").method("initView"),
        klass("$EXPLORE.ExploreXTabFeedFragment").method("initView"),
        klass("com.ss.android.ugc.aweme.toptab.ui.LiveDualFeedFragment").method("onViewCreated"),
        klass("com.ss.android.ugc.nearby.container.NearbyFragment").method("onViewCreated"),
    )

private val adaptFeed = method("adaptFeed") { strings(", desiredBottomSpaceHeight:") }

private val feedSpaceForBar =
    adaptFeed.point("feedSpaceForBar") { string(", desiredBottomSpaceHeight:") }
        .next { opcode(Opcode.SGET) }
        .field()

private val barHeight =
    method("barHeight") {
        inClass(klass(adaptFeed.owner))
        params()
        returns(Type.Int)
    }

private val videoFitRules =
    method("videoFitRules") {
        params()
        returns("com.ss.android.ugc.aweme.experiment.FeedAdaptionMultiContainerSettingsConfig")
    }

// TikTok's rules only cover For You. The first video there, ads and the videos of other pages have
// the whole screen as their container, with this limit.
private val wholeScreenCropLimit =
    method("wholeScreenCropLimit") {
        inClass(
            klass("$CELL_ADAPTION.strategy.FeedVideoAdaptionStrategyFactory"),
            inherited = true,
        )
        name("getWidthThreshold")
        returns(Type.Float)
    }

private val changeBarTheme = method("changeBarTheme") { strings("changeBackground isDark: ") }

private val setBarColor =
    method("setBarColor") {
        params(Type.Int)
        returns(Type.Void)
        calledBy(changeBarTheme)
        calls {
            owner(Type.View)
            name("setBackgroundColor")
        }
    }

// Tablets have a bar of their own, which the other calls color.
private val barBackground =
    setBarColor.point("barBackground") {
        invokeVirtual { name("setBackgroundColor") }
        argument(0) { field { owner(setBarColor.owner) } }
    }
