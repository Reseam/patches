// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.reddit.core

import app.reseam.patch.CodeScope
import app.reseam.patch.MethodLocal
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.reddit.swipes.bindings.IgnoredDrag

private const val FUNCTION1 = "Lkotlin/jvm/functions/Function1;"
private const val ORIENTATION = "androidx.compose.foundation.gestures.Orientation"

// Compose defaults mask: every parameter except the modifier, state and orientation.
private const val DRAGGABLE_DEFAULTS = 0b11111100

// AndroidView(factory, modifier, update, composer, changed, default). Reddit renames it along with Modifier and Composer,
// and keeps the name of the lambda that calls it again.
private val androidViewComposable = klass("androidx.compose.ui.viewinterop.AndroidView_androidKt\$AndroidView\$1")
    .method("invoke") { returns(Type.Void) }
    .point { invokeStatic { returns(Type.Void); paramCount(6) } }
    .callee("androidView")

val composer: String get() = androidViewComposable.parameterTypes[3]

val modifier: String get() = androidViewComposable.parameterTypes[1]

// Modifier.Companion, the empty modifier: the Modifier whose toString is "Modifier", held in its own static field.
private val modifierCompanionClass = klass("modifierCompanion") {
    strings("Modifier")
    implements(modifier)
}
private val modifierCompanion = objectInstance("modifierCompanion", modifierCompanionClass)

/** Composes the Android view [factory] makes, handing it to [update] on every recomposition. */
fun CodeScope.androidView(factory: ValueRef, update: ValueRef, composer: ValueRef) {
    call(androidViewComposable, factory, staticField(modifierCompanion), update, composer, int(0), int(0))
}

private val draggable = method("draggable") {
    returns(modifier)
    paramCount(10)
    param(2, ORIENTATION)
}
private val draggableState =
    ownerOfCoroutine("draggableState", "androidx.compose.foundation.gestures.DefaultDraggableState\$drag\$2")

/** [modifier] that takes horizontal drags and ignores them, so a swipe is not taken for a tap. */
fun CodeScope.ignoringSwipes(modifier: ValueRef): ValueRef = call(
    draggable, modifier,
    newInstance(draggableState.descriptor, "($FUNCTION1)V", newInstance(IgnoredDrag.descriptor)),
    enumValue(ORIENTATION, "Horizontal"),
    bool(true), nullObject, bool(false), nullObject, nullObject, bool(false), int(DRAGGABLE_DEFAULTS),
)

/** The one class implementing Composer, which inlined layouts pass around. */
val composerImpl: String get() = klass("composerImpl") { implements(composer) }.descriptor

// Big composables reuse their Composer parameter's register, so it is kept from entry.
fun MethodTarget.composerAtEntry(): MethodLocal =
    reserveLocal("composer", composer).also { local -> before { local(local).assign(paramOfType(composer)) } }

/** For a composable lambda, whose Composer arrives untyped as parameter [index]. */
fun MethodTarget.composerAtEntry(index: Int): MethodLocal =
    reserveLocal("composer", composer).also { local -> before { local(local).assign(param(index).cast(composer)) } }
