// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.ExtMethod
import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patches.youtube.core.MAIN_ACTIVITY
import app.reseam.patches.youtube.core.YOUTUBE

private val touchHooks = RunList<ExtMethod>()
private val keyHooks = RunList<ExtMethod>()

/** Runs `hook(activity, event)` before the main activity dispatches a touch; true consumes the touch. */
fun hookMainActivityTouch(hook: ExtMethod) = touchHooks.add(hook)

/** Runs `hook(activity, event)` before the main activity dispatches a key; true consumes the key. */
fun hookMainActivityKey(hook: ExtMethod) = keyHooks.add(hook)

val mainActivityInputHook = patch {
    compatibleWith(YOUTUBE)

    afterDependents {
        hookDispatch("dispatchTouchEvent", "android.view.MotionEvent", touchHooks.values)
        hookDispatch("dispatchKeyEvent", "android.view.KeyEvent", keyHooks.values)
    }
}

private fun PatchRuntime.hookDispatch(name: String, event: String, hooks: List<ExtMethod>) {
    if (hooks.isEmpty()) return
    val activity = klass(MAIN_ACTIVITY)
    val proto = "(L${event.replace('.', '/')};)Z"
    val existing = activity.classDef.method(name, proto)
    val target = if (existing != null) {
        methodTarget("activity $name") { existing }
    } else {
        val superclass = checkNotNull(activity.classDef.info.superclass)
        generateSequence(bytecode.findClass(superclass)) { it.info.superclass?.let(bytecode::findClass) }
            .firstNotNullOfOrNull { it.method(name, proto) }
            ?.let { it.setAccessFlags(it.info.accessFlags.toInt() and AccessFlags.FINAL.inv()) }
        activity.addMethod(name, proto) {
            returnValue(thisObject.callSuper(superclass, name, proto, param(0)))
        }
    }
    target.before { hooks.forEach { hook -> whenTrue(call(hook, thisObject, param(0))) { returnTrue() } } }
}
