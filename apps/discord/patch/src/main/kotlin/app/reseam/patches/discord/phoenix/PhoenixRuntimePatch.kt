// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.discord.phoenix

import app.reseam.discord.phoenix.bridge.bindings.PhoenixBridge
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.referencedRegisters
import app.reseam.patch.dex.stringValue
import app.reseam.patch.dex.writers
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patches.discord.core.DISCORD

val phoenixRuntime = patch {
    compatibleWith(DISCORD)
    dependsOn(phoenixMotionValues)

    execute {
        val missing = RuntimeNames.used - bridgeNames()
        check(missing.isEmpty()) { "Discord's Phoenix bridge lacks names the runtime uses, regenerate its schema: ${missing.joinToString()}" }

        appEntry { PhoenixBridge.start(application) }
        hostCall.before {
            val frame = PhoenixBridge.invoke(thisObject, param(0))
            whenNull(frame) { returnValue(PhoenixBridge.taken(param(0))) }
            param(0).assign(frame)
        }
        hostCall.after { returnValue(PhoenixBridge.reply(param(0), result)) }
        gatewayFrame.before {
            val frame = PhoenixBridge.inbound(param(1), param(2), param(3))
            whenNull(frame) { returnTrue() }
            param(2).assign(frame)
        }
        eventFrame.before {
            val frame = PhoenixBridge.deliver(param(0), capture("frame"))
            whenNull(frame) { returnVoid() }
            capture("frame").assign(frame)
        }
        eventSender.after { PhoenixBridge.delivered() }
        applyOps.before {
            val batch = PhoenixBridge.views(param(0), param(1))
            param(0).assign(batch)
            param(1).assign(batch.size())
        }
        val redirected = bytecode.redirectCalls("com.discord.nativeapp.leyline.bridge.WasmRuntime", "nativeDispatch", PhoenixBridge.dispatch)
        check(redirected > 0) { "Discord's Phoenix bridge dispatch moved, the runtime can't intercept guest events" }
        PhoenixBridge.names.implement { returnValue(staticField(nameTable)) }
        PhoenixBridge.props.implement { returnValue(staticField(viewProps)) }
        PhoenixBridge.render.implement {
            param(0).cast(guestApplyOps.owner).call(guestApplyOps, param(1), param(2))
            returnVoid()
        }
        PhoenixBridge.call.implement { returnValue(param(0).cast(hostCall.owner).call(hostCall, param(1))) }
        PhoenixBridge.guestThread.implement { returnValue(param(0).cast(hostCall.owner).field(guestThread)) }
        PhoenixBridge.enqueue.implement {
            val entry = newInstance(queueEntry.owner, queueEntry.proto, param(1), *Array(queueEntry.parameterTypes.size - 1) { nullObject })
            val item = newInstance(queueItem.owner, queueItem.proto, entry)
            param(0).cast(eventSender.owner).field(eventQueue).call(queueAdd, item)
            returnVoid()
        }
    }
}

private object RuntimeNames {
    val used = javaClass.getResource("/META-INF/phoenix/host-names.txt")!!.readText().lines().filter(String::isNotEmpty)
}

private val hostCall = method("hostCall") {
    strings("malformed call frame (")
    params("[B")
    returns("[B")
}

private val guestHost = classTarget("guestHost") { hostCall.method.classDef }

private val guestThread = guestHost.fieldOfType("android.os.HandlerThread")

private val gatewayFrame = method("gatewayFrame") {
    strings(" bytes wait for the guest, closing to resume")
    returns(Type.Boolean)
    paramCount(4)
}

// GuestHost.applyOps hands each batch to the UIManager module, which parses it here. Only the batch and
// its length are pinned: the rest of the signature changes between builds.
private val applyOps = method("applyOps") {
    strings("view wire version?")
    param(0, "[B")
    param(1, Type.Int)
    paramCount(3)
}

private val guestApplyOps = method("guestApplyOps") {
    inClass(guestHost)
    strings("UIManager")
    params("[B", Type.Int)
    returns(Type.Void)
}

private val viewProps = method("viewPropTable") {
    name("<clinit>")
    strings("accessibilityId", "swipeStages", "rowAccessibilityActions")
}.field("viewProps") { type("[Ljava/lang/String;") }

// A class initializer splits newline-joined literals into the host-name table, indexed by name id.
private val nameTableClinit = method("bridgeNameTable") {
    name("<clinit>")
    stringsContaining("\nNetworking.request\n")
    returns(Type.Void)
    paramCount(0)
}

// The literals can break off inside a name, and only the array holds them in the table's order.
private fun bridgeNames() = nameTableClinit.method.run {
    val array = instructions.indexOfFirst { it.opcode == Opcode.FILLED_NEW_ARRAY }
    instructions[array].referencedRegisters
        .joinToString("") { literal -> instructions[writers(array, literal)!!.indices.single()].stringValue!! }
        .split('\n').toSet()
}

private val nameTable = nameTableClinit.field("bridgeNames") { type("[Ljava/lang/String;") }

// The host queues an event as its frame in an entry, the entry in an item, and the item on its queue.
private val eventSender = method("eventSender") { strings("guest.enqueue:?") }

private val entryCreation = eventSender.point("eventEntry") { invokeDirect { name("<init>"); hasParam("[B") } }

private val eventFrame = entryCreation.captureArgumentAs("frame", 1)

private val queueEntry = entryCreation.callee("eventQueueEntry")

private val queueItem = entryCreation.next { invokeDirect { name("<init>") } }.callee("eventQueueItem")

private val queueAdd = entryCreation.next { invokeVirtual { paramCount(1) } }.callee("eventQueueAdd")

private val eventQueue = eventSender.point("eventQueue") { opcode(Opcode.IGET_OBJECT) }.field("eventQueue")
