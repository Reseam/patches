// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.media

import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.reserveLocal
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.PADDING_MASK_VERTICAL
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.captureArguments
import app.reseam.patches.x.core.capturedArguments
import app.reseam.patches.x.core.drawableId
import app.reseam.patches.x.core.postHeader
import app.reseam.patches.x.core.postOptionsState
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.with
import app.reseam.patches.x.core.xIcon
import app.reseam.patches.x.core.xSettings
import app.reseam.x.compose.bindings.DownloadClick
import app.reseam.x.download.bindings.DownloadButton
import app.reseam.x.settings.MediaSettings
import app.reseam.x.settings.XStrings

val downloadButton = patch(XPatchStrings.downloadButton) {
    description(XPatchStrings.downloadButtonDescription)
    compatibleWith(X)
    dependsOn(saveMedia, shownPosts)
    settings(xSettings, section(XSettingsPages.Media, XStrings.sectionMedia, MediaSettings.downloadButton, MediaSettings.saveAllMedia))

    execute {
        val downloadIcon = drawableId("ic_vector_arrow_inbox")
        val (optionsButton, postHeaders) = postHeader()
        val clickable = optionsButton.point { invokeStatic { hasParam(FUNCTION0); returns(MODIFIER) } }.callee("clickable")
        val drawIcon = optionsButton.point { invokeStatic { hasParam(xIcon.descriptor); hasParam(COMPOSER) } }.callee("drawIcon")
        DownloadClick.invoke.implement {
            DownloadButton.saveAll(thisObject.fieldOfType(Type.Object))
            returnValue(staticField(unitInstance))
        }
        appEntry { DownloadButton.initButton(application) }

        // The download button repeats the menu button's size, clickable and icon calls with its own
        // size, click, icon and tint, so it sits in the same header row with the same placement.
        val downloadMedia = optionsButton.reserveLocal("downloadMedia", Type.Object)
        val downloadModifier = optionsButton.reserveLocal("downloadModifier", MODIFIER)
        val downloadTint = optionsButton.reserveLocal("downloadTint", Type.Long)
        val padding = postHeaders.points { calls(optionsButton) }.all.first()
            .previous { invokeStatic { params(MODIFIER, Type.Float, Type.Float, Type.Float, Type.Float, Type.Int); returns(MODIFIER) } }
            .callee("padding")
        val size = optionsButton.point { invokeStatic { params(MODIFIER, Type.Float); returns(MODIFIER) } }.callee("size")
        optionsButton.point { calls(size) }.captureArgumentAs("base", 0).before {
            local(downloadMedia).assign(DownloadButton.downloadTarget(paramOfType(postOptionsState.descriptor)))
            whenNotNull(local(downloadMedia)) {
                // Spacing outside the clickable keeps the gaps to its neighbours untappable.
                val spacing = DownloadButton.iconSpacing()
                val spaced = call(padding, capture("base"), spacing, spacing, spacing, spacing, int(PADDING_MASK_VERTICAL))
                local(downloadModifier).assign(call(size, spaced, DownloadButton.iconSize()))
            }
        }
        // The menu icon is the secondary text color at half alpha; the download icon takes it at full.
        optionsButton.point { invokeStatic { params(Type.Float, Type.Long); returns(Type.Long) } }
            .captureArgumentAs("color", 1)
            .before { local(downloadTint).assign(capture("color")) }
        optionsButton.point { calls(clickable) }.captureArguments(clickable).before {
            whenNotNull(local(downloadMedia)) {
                val click = newInstance(DownloadClick.descriptor, "(${Type.Object})V", local(downloadMedia))
                val args = capturedArguments(clickable)
                    .with(clickable, FUNCTION0, click)
                    .with(clickable, MODIFIER, local(downloadModifier))
                local(downloadModifier).assign(call(clickable, *args.toTypedArray()))
            }
        }
        optionsButton.point { calls(drawIcon) }.captureArguments(drawIcon).before {
            whenNotNull(local(downloadModifier)) {
                val types = drawIcon.parameterTypes
                val args = capturedArguments(drawIcon)
                    .with(drawIcon, xIcon.descriptor, newInstance(xIcon.descriptor, "(IZ)V", int(downloadIcon), bool(false)))
                    .with(drawIcon, Type.String, DownloadButton.downloadLabel())
                    .with(drawIcon, MODIFIER, local(downloadModifier))
                    .with(drawIcon, Type.Long, local(downloadTint))
                    .toMutableList()
                // The changed flags follow the composer; none of the menu icon's stability carries over.
                args[types.indexOf(COMPOSER) + 1] = int(0)
                call(drawIcon, *args.toTypedArray())
            }
        }
    }
}
