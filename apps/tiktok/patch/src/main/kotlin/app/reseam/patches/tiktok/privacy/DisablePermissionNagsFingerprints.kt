// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.privacy

import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method

// TikTok asks for runtime permissions through ByteDance's permission library, which answers each
// permission with one of these verdicts; their names survive obfuscation.
private val permissionVerdict =
    klass("permissionVerdict") {
        enumConstants("GRANTED", "DENIED_PERMANENT", "THIS_OPERATION_NOT_PERMITTED")
    }

// Pairs a permission's name with its verdict.
private val permissionResult =
    klass("permissionResult") {
        hasInstanceField("java.lang.String")
        hasInstanceField(permissionVerdict.descriptor)
    }

// A request reports its results here, or calls onCanceled when it never ran.
private val requestResults =
    method("requestResults") {
        params("[${permissionResult.descriptor}")
        flags(AccessFlags.ABSTRACT)
    }

private val requestCallback = klass(requestResults.owner)

internal val requestCanceled = requestCallback.method("onCanceled")

// Holds a request's permissions beside its callback and privacy certificate.
internal val requestConfig =
    klass("requestConfig") {
        hasInstanceField(requestCallback.descriptor)
        hasInstanceField("com.bytedance.bpea.basics.Cert")
    }

// Starts a request; it already cancels it when the asking screen has gone away.
internal val requestStart =
    method("requestStart") {
        params(requestCallback.descriptor)
        calls(requestCanceled)
    }
