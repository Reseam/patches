// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.profile

import app.reseam.patch.CodeScope
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Method
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.enabledWhile
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patch.types.FieldRef
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.MODIFIER
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.xSettings
import app.reseam.x.profile.bindings.ProfileTopBar
import app.reseam.x.settings.ProfileSettings
import app.reseam.x.settings.XStrings

val hideProfileTopBar = patch(XPatchStrings.hideProfileTopBar) {
    description(XPatchStrings.hideProfileTopBarDescription)
    compatibleWith(X)
    settings(
        xSettings,
        section(XSettingsPages.Profile, XStrings.sectionProfile, ProfileSettings.hideProfileTopBar, ProfileSettings.hideProfileTabs),
    )

    execute {
        ProfileTopBar.read.implement { returnValue(param(0).cast(floatState.descriptor).call(getFloat)) }
        ProfileTopBar.write.implement {
            param(0).cast(floatState.descriptor).call(setFloat, param(1))
            returnVoid()
        }
        appEntry { ProfileTopBar.initTopBar(application) }
        enabledWhile(ProfileSettings.hideProfileTabs, ProfileSettings.hideProfileTopBar)

        gate(ProfileSettings.hideProfileTopBar) {
            collapsingTopBar.before {
                val header = header(paramOfType(getHeader.owner))
                ProfileTopBar.draws(
                    header.field(collapsedHeight),
                    header.field(headerOffset),
                    header.field(headerHeight),
                    header.field(tabsHeight),
                )
            }
            // The bar redraws itself with the modifier it was given, so moving it from inside would add up.
            collapsingTopBar.point { calls(profileTopBar) }
                .captureArgumentAs("modifier", profileTopBar.parameterTypes.indexOf(MODIFIER), MODIFIER)
                .before { capture("modifier").assign(call(moveBy, capture("modifier"), float(0f), ProfileTopBar.contentOffset())) }
            tabsPosition.after { returnValue(ProfileTopBar.tabsPosition(param(0).field(collapsedHeight), result)) }

            onPreScroll.before {
                ProfileTopBar.scrollStarts()
                whenCollapsing { header -> ProfileTopBar.scrolls(header.field(collapsedHeight), paramOfType(Type.Long)) }
            }
            onPreScroll.after { returnValue(ProfileTopBar.takeScroll(result)) }
            onPostFling.before { whenCollapsing { header -> ProfileTopBar.scrollEnds(header.field(collapsedHeight)) } }
        }
    }
}

// R8 merged the header's scroll handler with Compose's own for bottom bars.
private fun CodeScope.whenCollapsing(block: CodeScope.(ValueRef) -> Unit) {
    val behavior = thisObject.fieldOfType(Type.Object)
    whenInstanceOf(behavior, getHeader.owner) { block(header(behavior.cast(getHeader.owner))) }
}

private fun CodeScope.header(behavior: ValueRef): ValueRef = behavior.callInterface(getHeader.owner, getHeader.name, getHeader.proto)

private val floatState = klass("floatState") { strings("MutableFloatState(value=") }

private val getFloat = method("getFloat") {
    inClass(floatState)
    params()
    returns(Type.Float)
}

private val setFloat = methodTarget("setFloat") { floatState.classDef.virtualMethods.single { it.parameterTypes == listOf(Type.Float) } }

private val profileTopBar = method("profileTopBar") {
    hasParam(profileMenuItems.descriptor)
    hasParam(COMPOSER)
}

private val collapsingTopBar = methodTarget("collapsingTopBar") {
    methods("profileTopBarCallers") { calls(profileTopBar) }.all.map { it.method }.single { headerGetters(it).isNotEmpty() }
}

private val getHeader = methodTarget("getHeader") { headerGetters(collapsingTopBar.method).single() }

private val header = classTarget("header") { bytecode.findClass(getHeader.returnType)!! }

// The only state of the header with a setter.
private val headerOffset = method("setHeaderOffset") {
    inClass(header)
    params(Type.Float)
}.field("headerOffset") { type(floatState.descriptor) }

private val onPreScroll = method("onPreScroll") {
    params(Type.Int, Type.Long)
    accesses { owner(header.descriptor) }
}

private val onPostFling = method("onPostFling") {
    inClass(klass(onPreScroll.owner))
    params(Type.Long, Type.Long, "Lkotlin/coroutines/Continuation;")
}

// Of the states the scroll handler reads, the header's own methods don't read this one.
private val collapsedHeight = fieldTarget("collapsedHeight") {
    (statesRead(onPreScroll.method) - header.classDef.virtualMethods.flatMap { statesRead(it) }.toSet()).single()
}

// The scroll handler reads the header's height, but not that of its tabs. Both are below zero.
private val headerHeight = fieldTarget("headerHeight") { (heights() intersect statesRead(onPreScroll.method)).single() }
private val tabsHeight = fieldTarget("tabsHeight") { (heights() - statesRead(onPreScroll.method)).single() }

private val tabsPosition = method("tabsPosition") {
    params(header.descriptor)
    returns(Type.Float)
}

// Modifier.offset. Modifier.absoluteOffset lacks the flag for right-to-left layouts.
private val moveBy = method("moveBy") {
    calls(klass("offsetElement") { strings("OffsetModifierElement(x=") }.method("<init>"))
    literals(1L)
}

/** The getters of [drawer]'s parameters that give an object with [floatState]s. */
private fun PatchRuntime.headerGetters(drawer: Method): List<Method> =
    drawer.parameterTypes.distinct().mapNotNull(bytecode::findClass).flatMap { it.virtualMethods }.filter { getter ->
        getter.parameterTypes.isEmpty() &&
            bytecode.findClass(getter.returnType)?.instanceFields.orEmpty().any { it.fieldType == floatState.descriptor }
    }

/** The states that both getters of how far the header and its tabs are collapsed read. */
private fun PatchRuntime.heights(): Set<FieldRef> =
    header.classDef.virtualMethods.map { statesRead(it) }.filter { it.size > 1 }.reduce { some, others -> some intersect others }

private fun PatchRuntime.statesRead(method: Method): Set<FieldRef> =
    method.instructions.mapNotNull { it.fieldRef }
        .filter { it.definingClass == header.descriptor && it.fieldType == floatState.descriptor }
        .toSet()
