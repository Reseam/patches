// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtubecommon

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.reserveLocal
import app.reseam.youtube.litho.bindings.LithoFilter
import app.reseam.youtube.litho.bindings.LithoRenders

internal fun PatchRuntime.installLithoHooks() {
    // Hook both providers and keep their model representation: some components (notably
    // expandable community posts) serialize UPB models back to protobuf, which the FlatBuffer
    // implementation of the same interface cannot. YouTube Music has dropped the FlatBuffer one.
    flatbufferElementParsers.all.forEach { it.before { param(0).assign(LithoFilter.prepareProtoBuffer(param(0))) } }
    upbElementParser.before { param(0).assign(LithoFilter.prepareProtoBuffer(param(0))) }

    // A tree's components take its root's own bytes. Templates are materialized into new
    // elements natively, so a parsed buffer cannot be traced to the tree built from it, and the
    // materialized root does not carry its identifier; the conversion context does.
    val outerTree = elementTreeBuild.reserveLocal("outerTree", Type.Object)
    elementTreeBuild.before {
        local(outerTree).assign(LithoFilter.enterTree(param(2), param(1).field(conversionContextIdentifier)))
    }
    elementTreeBuild.after { LithoFilter.exitTree(local(outerTree)) }
    LithoFilter.encodeElement.implement {
        whenInstanceOf(param(0), upbElementEncode.owner) {
            returnValue(param(0).cast(upbElementEncode.owner).call(upbElementEncode))
        }
        returnNull()
    }

    // An element keeps its rendered component until its builder changes, so a tree that renders again once its
    // data arrives drops that cache first.
    val outerLayout = componentTreeLayout.reserveLocal("outerLayout", Type.Object)
    componentTreeLayout.before { local(outerLayout).assign(LithoRenders.enterLayout(thisObject)) }
    componentTreeLayout.after { LithoRenders.exitLayout(local(outerLayout)) }
    elementRenders.forEach {
        val outerElement = reserveLocal("outerElement", Type.Object)
        point("elementRenderCache") { checkCast(component.descriptor) }
            .previous { invokeVirtual { owner("java.util.concurrent.atomic.AtomicReference"); name("get") } }
            .captureArgumentAs("cache", 0).before { local(outerElement).assign(LithoRenders.enterElement(capture("cache"))) }
        after { LithoRenders.exitElement(local(outerElement)) }
    }
    val outerObserver = componentObserved.reserveLocal("outerObserver", Type.Object)
    componentObserved.before { local(outerObserver).assign(LithoRenders.enterObserver(thisObject)) }
    componentObserved.after { LithoRenders.exitObserver(local(outerObserver)) }
    LithoRenders.observeAgain.implement {
        // YouTube Music passes the component, which the observer does not read.
        val arguments = componentObserved.parameterTypes.map { nullObject }.toTypedArray()
        param(0).cast(COMPONENT_OBSERVER).callVirtual(COMPONENT_OBSERVER, componentObserved.name, componentObserved.proto, *arguments)
        returnVoid()
    }
    LithoRenders.renderAgain.implement {
        val tree = param(0).cast(componentTree.descriptor)
        val root = tree.call(componentTreeRoot)
        whenNotNull(root) { tree.call(componentTreeSetRoot, root.call(componentWithNewId), int(-1), int(-1), nullObject) }
        returnVoid()
    }

    lithoLayoutExecutor.before {
        param(0).assign(LithoFilter.layoutThreadCount(param(0)))
        param(1).assign(LithoFilter.layoutThreadCount(param(1)))
    }
    lithoLayoutExecutor.after { LithoRenders.layoutPoolCreated(thisObject) }

    // Keep the optional accessibility properties in method locals: recursive component
    // creation must not overwrite a parent's values through shared extension state.
    val accessibilityId = componentCreate.reserveLocal("accessibilityId", Type.String)
    val accessibilityText = componentCreate.reserveLocal("accessibilityText", Type.String)
    componentCreate.point("componentAccessibility") {
        invokeStatic { owner(accessibilityProperties.owner); returns(Type.Void) }
    }.captureArgumentAs("accessibility", 0).before {
        local(accessibilityId).assign(capture("accessibility").call(accessibilityIdentifier))
        local(accessibilityText).assign(capture("accessibility").call(accessibilityDescription))
    }

    // Filtering happens at the return, after the component is fully built. Returning earlier
    // leaves the litho tree half-constructed, which costs memory and stalls layout.
    componentCreateReturn.before {
        val filtered = LithoFilter.isFiltered(param(1).field(conversionContextIdentifier), local(accessibilityId), local(accessibilityText), param(1).field(conversionContextPath), param(2))
        whenTrue(filtered) {
            returnValue(call(emptyComponentBuilder, param(0)).field(emptyComponentField))
        }
    }
}

// Accessibility roles are mapped to Android widgets here. The first two empty checks guard
// the identifier and spoken description; follow their producers instead of obfuscated names.
private val accessibilityProperties = method("accessibilityProperties") {
    strings("android.widget.ToggleButton", "android.widget.Spinner")
    returns(Type.Void)
}

private val accessibilityIdentifierCheck = accessibilityProperties.point {
    invokeStatic { owner("android.text.TextUtils"); name("isEmpty") }
}

private val accessibilityIdentifier = accessibilityIdentifierCheck.writer(0)
    .previous { invokeInterface { returns(Type.String) } }.callee("accessibilityIdentifier")
private val accessibilityDescription = accessibilityIdentifierCheck
    .next { invokeStatic { owner("android.text.TextUtils"); name("isEmpty") } }
    .writer(0).previous { invokeInterface { returns(Type.String) } }.callee("accessibilityDescription")
