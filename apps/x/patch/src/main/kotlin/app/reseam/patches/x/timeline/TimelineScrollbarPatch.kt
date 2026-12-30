// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.timeline

import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.FUNCTION1
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.forceFlagWhen
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.xSettings
import app.reseam.x.compose.bindings.ScrollbarTouch
import app.reseam.x.settings.TimelineSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.timeline.bindings.TimelineScrollbar

val timelineScrollbar = patch(XPatchStrings.timelineScrollbar) {
    description(XPatchStrings.timelineScrollbarDescription)
    compatibleWith(X)
    settings(xSettings, section(XSettingsPages.Home, XStrings.sectionTimeline, TimelineSettings.timelineScrollbar))

    execute {
        TimelineScrollbar.newTouchModifier.implement {
            val filter = newInstance(touchFilter.descriptor, "()V")
            filter.set(onTouchEvent, newInstance(ScrollbarTouch.descriptor, "(${Type.Object})V", param(0)))
            returnValue(filter)
        }
        TimelineScrollbar.keepGesture.implement {
            param(0).cast(touchFilter.descriptor).set(disallowIntercept, bool(true))
            returnVoid()
        }
        ScrollbarTouch.invoke.implement {
            val handled = TimelineScrollbar.onTouch(
                thisObject.fieldOfType(Type.Object).cast(WEAK_REFERENCE),
                param(0).cast(MOTION_EVENT),
            )
            returnValue(callStatic("java.lang.Boolean", "valueOf", "(Z)Ljava/lang/Boolean;", handled))
        }
        TimelineScrollbar.layout.implement { returnValue(param(0).cast(listState).call(listLayout)) }
        TimelineScrollbar.rowCount.implement { returnValue(param(0).cast(listLayout.returnType).field(rowCount)) }
        TimelineScrollbar.shownRows.implement { returnValue(param(0).cast(listLayout.returnType).fieldOfType(Type.List)) }
        TimelineScrollbar.rowIndex.implement { returnValue(param(0).cast(rowIndex.owner).field(rowIndex)) }
        TimelineScrollbar.width.implement { returnValue(param(0).cast(listLayout.returnType).callVirtual(listLayout.returnType, "getWidth", "()I")) }
        TimelineScrollbar.height.implement { returnValue(param(0).cast(listLayout.returnType).callVirtual(listLayout.returnType, "getHeight", "()I")) }
        TimelineScrollbar.scrollTo.implement {
            param(0).cast(listState).call(requestScroll, param(1), int(0))
            returnVoid()
        }

        forceFlagWhen(", isPtrScrollIndicatorEnabled=", TimelineSettings.timelineScrollbar, true)
        gate(TimelineSettings.timelineScrollbar) {
            scrollbar.point { string(SCROLLBAR_ALPHA) }
                .next { invokeStatic { hasParam(Type.String); hasParam(Type.Float) } }
                .captureArgumentAs("alpha", 0)
                .before { capture("alpha").assign(float(1f)) }
            drawThumb.point { resultOf(listLayout.returnType) }
                .captureAs("layout")
                .after { whenTrue(TimelineScrollbar.fits(capture("layout"))) { returnValue(staticField(unitInstance)) } }
            scrollbar.after {
                val touch = TimelineScrollbar.touchModifier(param(scrollbar.parameterTypes.indexOf(listState))).cast(MODIFIER)
                returnValue(result.callInterface(MODIFIER, thenModifier.name, thenModifier.proto, touch))
            }
        }
    }
}

private const val SCROLLBAR_ALPHA = "lazyListScrollBarAlpha"
private const val WEAK_REFERENCE = "Ljava/lang/ref/WeakReference;"
private const val MOTION_EVENT = "Landroid/view/MotionEvent;"

private val scrollbar = method("listScrollbar") {
    strings(SCROLLBAR_ALPHA)
    returns(MODIFIER)
}

private val listState get() = scrollbar.parameterTypes[1]

private val drawThumb = classTarget("drawThumb") {
    scrollbar.point { invokeDirect { name("<init>"); hasParam(listState) } }.callee().method.classDef
}.method("invoke")

private val listLayout = drawThumb.point { invokeVirtual { owner(listState); params() } }.callee("listLayout")
private val rowCount = drawThumb.point { field { owner(listLayout.returnType); type(Type.Int) } }.field("rowCount")
private val rowIndex = drawThumb.point { invokeStatic { owner("kotlin.collections.CollectionsKt"); name("last") } }
    .next { field { type(Type.Int) } }
    .field("rowIndex")

private val requestScroll = method("requestScroll") {
    inClass(klass(listState))
    params(Type.Int, Type.Int)
    returns(Type.Void)
}

private val thenModifier = method("thenModifier") {
    inClass(klass(MODIFIER))
    params(MODIFIER)
    returns(MODIFIER)
}

private val touchFilter = klass("touchFilter") { strings("onTouchEvent") }
private val onTouchEvent = fieldTarget("onTouchEvent") { touchFilter.classDef.instanceFields.single { it.fieldType == FUNCTION1 }.ref }
private val disallowIntercept = fieldTarget("disallowIntercept") { touchFilter.classDef.instanceFields.single { it.fieldType == Type.Boolean }.ref }
