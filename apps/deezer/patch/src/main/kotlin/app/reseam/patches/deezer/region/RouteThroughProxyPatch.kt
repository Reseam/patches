// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.deezer.region

import app.reseam.deezer.proxy.bindings.DeezerProxy
import app.reseam.deezer.proxy.bindings.ProxyRoute
import app.reseam.deezer.proxy.bindings.SimCarrier
import app.reseam.deezer.settings.DeezerStrings
import app.reseam.deezer.settings.RegionSettings
import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.settings.section
import app.reseam.patches.deezer.DeezerPatchStrings
import app.reseam.patches.deezer.core.DEEZER
import app.reseam.patches.deezer.core.deezerSettings

private const val OBJECT = "java.lang.Object"
private const val ITERABLE = "Ljava/lang/Iterable;"
private const val ARRAY_LIST = "Ljava/util/ArrayList;"
private const val TELEPHONY_MANAGER = "android.telephony.TelephonyManager"

val routeThroughProxy = patch(DeezerPatchStrings.routeThroughProxy) {
    description(DeezerPatchStrings.routeThroughProxyDescription)
    compatibleWith(DEEZER)
    settings(deezerSettings, section(DeezerStrings.sectionRegion, RegionSettings.routeThroughProxy))

    execute {
        val intercept = interceptor.classDef.virtualMethods.single()
        ProxyRoute.target.classDef.addInterface(interceptor.descriptor)
        ProxyRoute.target.addMethod(intercept.name, intercept.proto) {
            returnValue(DeezerProxy.intercept(param(0)).cast(response.descriptor))
        }
        clientBuilder.method("build").before { DeezerProxy.install(thisObject.field(interceptors)) }

        DeezerProxy.request.implement { returnValue(param(0).cast(chain.descriptor).fieldOfType(request.descriptor)) }
        DeezerProxy.proceed.implement {
            returnValue(param(0).cast(chain.descriptor).call(chainProceed, param(1).cast(request.descriptor)))
        }
        DeezerProxy.url.implement {
            returnValue(param(0).cast(request.descriptor).fieldOfType(httpUrl.type).callVirtual(OBJECT, "toString", "()${Type.String}"))
        }
        DeezerProxy.requestHeader.implement {
            returnValue(param(0).cast(request.descriptor).fieldOfType(headers.descriptor).call(headersGet, param(1)))
        }
        DeezerProxy.responseHeader.implement {
            returnValue(param(0).cast(response.descriptor).fieldOfType(headers.descriptor).call(headersGet, param(1)))
        }
        DeezerProxy.reroute.implement {
            val builder = param(0).cast(request.descriptor).call(newBuilder)
            builder.call(requestBuilderUrl, param(1))
            builder.call(requestBuilderHeader, param(2), param(3))
            returnValue(builder.callVirtual(requestBuilder.descriptor, "build", "()${request.descriptor}"))
        }

        val simReads = listOf(
            SimCarrier.getSimCountryIso,
            SimCarrier.getNetworkCountryIso,
            SimCarrier.getSimOperator,
            SimCarrier.getNetworkOperator,
            SimCarrier.getSimOperatorName,
            SimCarrier.getNetworkOperatorName,
        )
        val redirected = simReads.sumOf { bytecode.redirectCalls(TELEPHONY_MANAGER, it.name, it) }
        check(redirected > 0) { "No TelephonyManager SIM reads to redirect" }
        log.info("Redirected $redirected SIM reads")
    }
}

private val chainProceed = method("chainProceed") { strings("network interceptor ") }

private val chain = classTarget("okHttpChain") { chainProceed.method.classDef }

private val request = classTarget("okHttpRequest") { bytecode.findClass(chainProceed.parameterTypes.single())!! }

private val response = classTarget("okHttpResponse") { bytecode.findClass(chainProceed.returnType)!! }

private val headers = classTarget("okHttpHeaders") {
    request.classDef.instanceFields.mapNotNull { bytecode.findClass(it.fieldType) }.single { ITERABLE in it.interfaces }
}

private val headersGet = headers.methods("headersGet") { params(Type.String); returns(Type.String) }.single()

private val interceptor = classTarget("okHttpInterceptor") {
    bytecode.classes.single { type ->
        type.isInterface && type.virtualMethods.singleOrNull()?.let { it.name == "intercept" && it.returnType == response.descriptor } == true
    }
}

private val clientInit = method("okHttpClientInit") { strings("Null interceptor: ") }

private val clientBuilder = classTarget("okHttpClientBuilder") { bytecode.findClass(clientInit.parameterTypes.single())!! }

private val addInterceptor = clientBuilder.methods("addInterceptor") { params(interceptor.descriptor) }.single()

private val interceptors = addInterceptor.field("interceptors") { type(ARRAY_LIST) }

private val requestBuilderUrl = method("requestBuilderUrl") {
    strings("ws:", "wss:")
    params(Type.String)
    returns(Type.Void)
}

private val requestBuilder = classTarget("okHttpRequestBuilder") { requestBuilderUrl.method.classDef }

private val httpUrl = requestBuilderUrl.field("httpUrl") { owner(requestBuilder.descriptor) }

private val newBuilder = request.methods("requestNewBuilder") { params(); returns(requestBuilder.descriptor) }.single()

private val requestBuilderHeader = requestBuilder.methods("requestBuilderHeader") {
    params(Type.String, Type.String)
    returns(Type.Void)
    calls { params(Type.String); returns(Type.Void) }
}.single()
