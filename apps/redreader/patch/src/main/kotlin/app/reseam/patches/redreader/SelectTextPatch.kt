// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.redreader

import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.skipWhen
import app.reseam.patches.universal.spoofSignature
import app.reseam.redreader.selection.bindings.TextSelection

private const val TEXT_VIEW = "android.widget.TextView"

// RedReader reads its Reddit API key with its own signing certificate, and Reddit answers nothing without one.
val selectText = patch(RedReaderPatchStrings.selectText) {
    description(RedReaderPatchStrings.selectTextDescription)
    compatibleWith(REDREADER)
    dependsOn(spoofSignature)

    execute {
        linkifiedTextView.method("<init>").after { TextSelection.allow(thisObject) }
        // The view handles touches on links alone. It ends the selection on every other touch and passes none on.
        linkTouch.point { invokeStatic { owner("android.text.Selection"); name("removeSelection") } }.skipWhen { bool(true) }
        linkTouch.after {
            whenFalse(result) {
                returnValue(thisObject.callSuper(TEXT_VIEW, "onTouchEvent", "(Landroid/view/MotionEvent;)Z", param(0)))
            }
        }
    }
}

private val linkifiedTextView = klass("org.quantumbadger.redreader.views.LinkifiedTextView")
private val linkTouch = linkifiedTextView.method("onTouchEvent")
