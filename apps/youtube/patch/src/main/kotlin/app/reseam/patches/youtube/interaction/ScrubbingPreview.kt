// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.interaction

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.youtube.core.YOUTUBE
import app.reseam.patches.youtube.core.YouTubeSettingsPages
import app.reseam.patches.youtube.core.youTubeSettings
import app.reseam.youtube.playerui.bindings.ScrubbingPreview
import app.reseam.youtube.settings.PlayerControlsSettings
import app.reseam.youtube.settings.YouTubeStrings

private const val POINT = "android.graphics.Point"
private const val OPTIONAL = "j\$.util.Optional"

val scrubbingPreview = patch {
    compatibleWith(YOUTUBE)
    settings(youTubeSettings, section(YouTubeSettingsPages.Controls, YouTubeStrings.sectionSeekbar, PlayerControlsSettings.scrubbingPreview))

    execute {
        ScrubbingPreview.scrubberPosition.implement {
            param(0).cast(seekbarClass.descriptor).call(seekbarScrubberPosition, param(1))
            returnVoid()
        }

        gate(PlayerControlsSettings.scrubbingPreview) {
            // The watch player's full-size preview keeps receiving scrub events and storyboard frames
            // while it is unavailable; only its own overlay stays hidden.
            fullPreviewAvailable.alwaysReturn(false)
            fullPreviewScrub.before { ScrubbingPreview.onScrub(param(0), param(fullPreviewScrub.parameterTypes.lastIndex)) }
            fullPreviewFrame.before {
                whenNotNull(param(0)) { ScrubbingPreview.onFrame(param(0).fieldOfType("android.graphics.Bitmap")) }
            }
            seekbarOnDraw.before { ScrubbingPreview.setSeekbar(thisObject) }
            scrubChapterTitle.point { invokeVirtual { owner(OPTIONAL); name("orElse") } }
                .next { resultOf(Type.Object) }
                .captureAs("chapter", Type.Object)
                .after { ScrubbingPreview.setChapter(capture("chapter")) }
            filmStripStateChange.point { opcode(Opcode.IPUT_OBJECT) }
                .before { ScrubbingPreview.setFilmStripState(param(0)) }
        }
    }
}

// Older releases do not name the overlay; its storyboard callback checks the ImageView attachment.
private val fullPreview = classTarget("fullPreview") {
    bytecode.findClass(fullPreviewFrame.owner) ?: error("The full-size scrubbing preview class is missing")
}

private val fullPreviewAvailable = method("fullPreviewAvailable") {
    inClass(fullPreview)
    flags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns(Type.Boolean)
    params()
}

// The scrub type comes first and the position last, whatever is between them.
private val fullPreviewScrub = method("fullPreviewScrub") {
    inClass(fullPreview)
    calls(fullPreviewAvailable)
    custom { parameterTypes.first() == Type.Int && parameterTypes.last() == Type.Long }
    returns(Type.Void)
}

private val fullPreviewFrame = method("fullPreviewFrame") {
    paramCount(1)
    returns(Type.Void)
    calls { owner("android.widget.ImageView"); name("isAttachedToWindow") }
}

// The overlay above the scrubber applies the chapter under the scrub position here; it keeps doing so while
// the small preview replaces the full-size one.
private val scrubChapterTitle = method("scrubChapterTitle") {
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns(Type.Void)
    calls { owner(OPTIONAL); name("isEmpty") }
    calls { owner(OPTIONAL); name("orElse") }
    calls { owner("android.widget.TextView"); name("setText") }
    calls { owner("android.text.TextUtils"); name("isEmpty") }
}

private val seekbarScrubberPosition = method("seekbarScrubberPosition") {
    inClass(seekbarClass)
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params(POINT)
    returns(Type.Void)
}

private val filmStripState = klass("filmStripState") { strings("USER_MANUALLY_OPENING", "AUTO_CLOSING") }

private val filmStripStateChange = method("filmStripStateChange") {
    params(filmStripState.descriptor)
    returns(Type.Void)
}
