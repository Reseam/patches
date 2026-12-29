// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.instagram.reels.pinned

import app.reseam.instagram.pinned.bindings.PeopleSearch
import app.reseam.instagram.pinned.bindings.SearchListener
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.addMethod
import app.reseam.patch.classTarget
import app.reseam.patch.descriptor
import app.reseam.patch.dex.ref
import app.reseam.patch.field
import app.reseam.patch.fieldTarget
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methodTarget
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patches.instagram.core.INSTAGRAM_ACTIVITY
import app.reseam.patches.instagram.core.USER_SESSION

internal const val SOURCE_NAME = "reseam_pinned"

private const val LOADER_MANAGER = "androidx.loader.app.LoaderManager"

internal fun PatchRuntime.implementPeopleSearch() {
    PeopleSearch.openSearch.implement {
        val activity = param(0).cast(INSTAGRAM_ACTIVITY)
        val session = param(1).cast(USER_SESSION)
        val loaders = call(loaderManagerOf, activity)
        val scheduler = newInstance(searchScheduler.owner, searchScheduler.proto, activity, loaders)
        val requests = newInstance(userSearchRequest.owner, proto(Type.Void, USER_SESSION), session)
        val search = call(searchMaker, nullObject, session, scheduler, requests, string(SOURCE_NAME), nullObject, bool(false))
        search.call(listenerSet, param(2).cast(listenerMethod.owner))
        returnValue(search)
    }
    PeopleSearch.setQuery.implement {
        param(0).cast(peopleSearch.descriptor).call(querySet, param(1))
        returnVoid()
    }
    PeopleSearch.results.implement { returnValue(param(0).cast(peopleSearch.descriptor).call(resultsRead).cast(Type.List)) }
    PeopleSearch.loading.implement { returnValue(param(0).cast(peopleSearch.descriptor).callVirtual(peopleSearch.descriptor, "isLoading", proto(Type.Boolean))) }
    PeopleSearch.loaded.implement {
        val source = param(0).cast(peopleSearch.descriptor).field(searchSource)
        returnValue(source.call(searchLoaded))
    }
    SearchListener.target.classDef.addInterface(listenerMethod.owner)
    SearchListener.target.addMethod(listenerMethod.name, listenerMethod.proto) {
        thisObject.call(SearchListener.searchChanged)
        returnVoid()
    }
}

private val loaderManagerOf = methodTarget("loaderManagerOf") {
    klass(LOADER_MANAGER).classDef.methods.single { it.parameterTypes.size == 1 && it.returnType.startsWith("L") }
}

private val searchStart = method("searchStart") { strings("queryBootstrap") }

private val peopleSearch = classTarget("peopleSearch") {
    klass(searchStart.owner).classDef.instanceFields.mapNotNull { bytecode.findClass(it.fieldType) }.single { it.interfaces.size == 2 }
}

private val userSearchRequest = methods("userSearchRequest") { strings("users/search/"); params(Type.String) }
    .single { userSearchCreated in klass(owner).classDef.methods.filter { it.name == "<init>" }.map { it.parameterTypes } }

private val userSearchCreated = listOf(descriptor(USER_SESSION))

private val searchMaker = method("searchMaker") {
    returns(peopleSearch.descriptor)
    hasParam(USER_SESSION)
    hasParam(klass(userSearchRequest.owner).classDef.interfaces.single())
}

private val searchScheduler = klass("searchScheduler") {
    implements(searchMaker.parameterTypes[2])
    custom { methods.any { it.name == "<init>" && it.parameterTypes == listOf(Type.Context, LOADER_MANAGER).map(::descriptor) } }
}.method("<init>") { params(Type.Context, LOADER_MANAGER) }

private val searchFinished = method("searchFinished") { inClass(klass(searchStart.owner)); name("onFinish") }

private val querySet = searchFinished.point { invokeInterface { params(Type.String) } }.callee("querySet")

private val listenerSet = searchFinished.point { invokeInterface { paramCount(1) } }.callee("listenerSet")

private val listenerMethod = methodTarget("listenerMethod") {
    klass(listenerSet.parameterTypes.single()).classDef.methods.single { it.parameterTypes.size == 3 }
}

private val answered = method("answered") { inClass(peopleSearch); name(listenerMethod.name); params(*listenerMethod.parameterTypes.toTypedArray()) }

private val resultsRead = answered.point { invokeInterface { params(); returns(Type.Object) } }.callee("resultsRead")

private val searchCreated = method("searchCreated") { inClass(peopleSearch); name("<init>") }

private val searchLoaded = searchCreated.point { invokeVirtual { name("isLoading") } }
    .next { invokeInterface { params(); returns(Type.Boolean) } }
    .callee("searchLoaded")

// The search itself sits behind the one that adds cached people.
private val searchSource = fieldTarget("searchSource") {
    peopleSearch.classDef.instanceFields.single { it.fieldType == searchLoaded.owner }.ref
}
