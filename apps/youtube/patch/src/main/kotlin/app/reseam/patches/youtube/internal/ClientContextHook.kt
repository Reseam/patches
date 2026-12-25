// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.CodeScope
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.MethodTarget
import app.reseam.patch.RunList
import app.reseam.patch.Type
import app.reseam.patch.ValueRef
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.returnType
import app.reseam.patch.field
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patch.settings.whenEnabled
import app.reseam.patches.youtube.core.YOUTUBE

private const val CLIENT_INFO = "com.google.protos.youtube.api.innertube.InnertubeContext\$ClientInfo"
private const val BUILD_VERSION = "android.os.Build\$VERSION"
private const val HELPER = "patch_setClientContext"

/** The request families whose client context a patch can rewrite. */
enum class ClientContextEndpoint { BROWSE, SEARCH, REEL, GUIDE, SETTINGS, CONFIG }

private class ClientInfoHook(val endpoint: ClientContextEndpoint, val emit: CodeScope.(ValueRef) -> Unit)

private val clientInfoHooks = RunList<ClientInfoHook>()

/**
 * Passes the OS name the app reports on [endpoint] requests through [hook], a static
 * `(String) -> String`. Call from `execute` of a patch that depends on [clientContextHook]; the
 * hooks are emitted once every dependent has registered.
 */
fun hookClientContextOsName(endpoint: ClientContextEndpoint, hook: ExtMethod) = hookClientInfo(endpoint, osNameField, hook)

/** Like [hookClientContextOsName], for the app version. */
fun hookClientContextAppVersion(endpoint: ClientContextEndpoint, hook: ExtMethod) = hookClientInfo(endpoint, appVersionField, hook)

/** Like [hookClientContextAppVersion] for browse requests, with the page that is asked for: `(version, browse id) -> version`. */
fun hookBrowseAppVersion(hook: ExtMethod) = hookBrowse(appVersionField, hook)

/** Like [hookBrowseAppVersion], for the kind of device: `(form factor, browse id) -> form factor`. */
fun hookBrowseFormFactor(hook: ExtMethod) = hookBrowse(formFactorField, hook)

private fun hookBrowse(field: FieldTarget, hook: ExtMethod) {
    clientInfoHooks.add(ClientInfoHook(ClientContextEndpoint.BROWSE) { clientInfo ->
        clientInfo.set(field, call(hook, clientInfo.field(field), thisObject.field(browseIdField)))
    })
}

private fun hookClientInfo(endpoint: ClientContextEndpoint, field: FieldTarget, hook: ExtMethod) {
    clientInfoHooks.add(ClientInfoHook(endpoint) { clientInfo -> clientInfo.set(field, call(hook, clientInfo.field(field))) })
}

/** A settings-gated constant override, emitted directly into the endpoint helper. */
fun overrideClientContextOsName(endpoint: ClientContextEndpoint, setting: ToggleSetting, value: String) {
    clientInfoHooks.add(ClientInfoHook(endpoint) { clientInfo ->
        whenEnabled(setting) { clientInfo.set(osNameField, string(value)) }
    })
}

/** Like [overrideClientContextOsName], for the app version. */
fun overrideClientContextAppVersion(endpoint: ClientContextEndpoint, setting: ToggleSetting, value: String) {
    clientInfoHooks.add(ClientInfoHook(endpoint) { clientInfo ->
        whenEnabled(setting) { clientInfo.set(appVersionField, string(value)) }
    })
}

/** Like [overrideClientContextOsName], for the kind of device the app reports. */
fun overrideClientContextFormFactor(endpoint: ClientContextEndpoint, setting: ToggleSetting, value: Int) {
    clientInfoHooks.add(ClientInfoHook(endpoint) { clientInfo ->
        whenEnabled(setting) { clientInfo.set(formFactorField, int(value)) }
    })
}

/**
 * Gives each endpoint class a `patch_setClientContext()` that rewrites the request's client info, and
 * calls it where the endpoint finishes building its body. The app has no single place that sets the
 * client info per request, so the helper is synthesised per endpoint class.
 */
val clientContextHook = patch {
    compatibleWith(YOUTUBE)

    afterDependents {
        val registeredHooks = clientInfoHooks.values.groupBy(ClientInfoHook::endpoint, ClientInfoHook::emit)
        for ((endpoint, hooks) in registeredHooks) {
            val sources = endpointSources(endpoint).distinctBy { it.owner }
            check(sources.isNotEmpty()) { "No $endpoint request constructors found" }
            log.debug("$endpoint client contexts: ${sources.size} endpoint classes")
            for (source in sources) {
                val endpointClass = classTarget("$endpoint endpoint class") {
                    bytecode.findClass(source.owner) ?: error("${source.owner} is missing")
                }
                // The endpoint's protected final no-arg method is where its request body is complete.
                val endpointBody = method("$endpoint endpoint body") {
                    inClass(endpointClass)
                    flags(AccessFlags.PROTECTED or AccessFlags.FINAL)
                    params()
                    returns(Type.Void)
                }
                // A reel endpoint has a body builder of the same shape, so only its base class is searched.
                val requestBase = classTarget("$endpoint request base class") {
                    bytecode.findClass(source.owner)?.superclass?.let(bytecode::findClass)
                        ?: error("The ${source.owner} request base class is missing")
                }
                val contextBuilder = method("$endpoint client-context builder") {
                    inClass(requestBase, inherited = true)
                    params()
                    returns(builderField.owner)
                }
                val helper = endpointClass.addMethod(HELPER, "()V", AccessFlags.PRIVATE or AccessFlags.FINAL) {
                    val clientInfo = thisObject
                        .call(contextBuilder)
                        .field(builderField)
                        .cast(clientInfoField.owner)
                        .field(clientInfoField)
                    whenNotNull(clientInfo) {
                        for (hook in hooks) hook(clientInfo)
                    }
                    returnVoid()
                }
                endpointBody.after { thisObject.call(helper) }
            }
        }
    }
}

// The one constructor that picks the OS name by form factor.
val clientContextConstructor = method("clientContextConstructor") {
    strings("Android Automotive")
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns(Type.Void)
}

val clientContextClass = classTarget("clientContextClass") {
    bytecode.findClass(clientContextConstructor.owner) ?: error("The client context class is missing")
}

val clientInfoBuilder = klass(CLIENT_INFO).method("createBuilder", inherited = true) { params() }

// The builder return type separates this from the method that returns a finished ClientInfo.
val clientContextBody = method("clientContextBody") {
    inClass(clientContextClass, inherited = true)
    params()
    returns(clientInfoBuilder.returnType)
}

// The String the body stores right after reading the SDK level is the OS name.
val osNameField = clientContextBody
    .point("sdkInt") { field { owner(BUILD_VERSION); name("SDK_INT") } }
    .next { opcode(Opcode.IPUT_OBJECT); field { owner(CLIENT_INFO); type(Type.String) } }
    .field()

// Protobuf keeps the builder storage name even when its class is obfuscated.
val builderField = fieldTarget("clientInfoBuilderStorage") {
    klass(clientInfoBuilder.returnType).field("instance").ref
}

// The placeholder context's first ClientInfo write is the primary one, distinguishing it from
// the second ClientInfo field used by newer context messages.
val dummyClientContext = method("dummyClientContext") { strings("10.29") }
val appVersionField = dummyClientContext.point("placeholder app version") { string("10.29") }
    .next { opcode(Opcode.IPUT_OBJECT); field { owner(CLIENT_INFO); type(Type.String) } }
    .field()
val clientInfoField = dummyClientContext.point("primaryClientInfo") { string("10.29") }
    .next { opcode(Opcode.IPUT_OBJECT); field { type(CLIENT_INFO) } }
    .field()

val browseEndpointParent = method("browseEndpointParent") {
    strings("browseId")
    params()
    returns(Type.String)
}

private val browseIdField = browseEndpointParent.point("browse id label") { string("browseId") }
    .next { invokeVirtual { params(Type.String, Type.String) } }
    .writer(2)
    .field("browse id field")

val searchEndpointParent = method("searchEndpointParent") {
    strings("searchFormData")
    flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    params()
    returns(Type.String)
    calls { name("toByteArray"); returns("[B") }
}

// Discover the request family actually shipped by this APK. Constructors distinguish
// endpoint implementations from other references to these routes (such as allowlists).
val reelEndpoints = methods("reelEndpoints") {
    stringsStartingWith("reel/")
    name("<init>")
}

val guideEndpoint = method("guideEndpoint") {
    strings("guide")
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns(Type.Void)
}

// Takes the same request services as the guide, which tells it from the unrelated constructors that name "config".
val configEndpoint = method("configEndpoint") {
    strings("config")
    name("<init>")
    param(0, guideEndpoint.parameterTypes.first())
}

private val settingsEndpoint = method("settingsEndpoint") {
    strings("account/get_setting")
    flags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns(Type.Void)
}

private fun endpointSources(endpoint: ClientContextEndpoint): List<MethodTarget> = when (endpoint) {
    ClientContextEndpoint.BROWSE -> listOf(browseEndpointParent)
    ClientContextEndpoint.SEARCH -> listOf(searchEndpointParent)
    ClientContextEndpoint.REEL -> reelEndpoints.all
    ClientContextEndpoint.GUIDE -> listOf(guideEndpoint)
    ClientContextEndpoint.SETTINGS -> listOf(settingsEndpoint)
    ClientContextEndpoint.CONFIG -> listOf(configEndpoint)
}
