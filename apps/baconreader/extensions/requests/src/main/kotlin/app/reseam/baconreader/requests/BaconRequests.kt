// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("BaconRequests")

package app.reseam.baconreader.requests

import app.reseam.runtime.Export
import com.onelouder.baconreader.reddit.Validated
import com.onelouder.baconreader.utils.JacksonMapper
import java.io.IOException
import org.codehaus.jackson.type.TypeReference

@Export
fun result(body: String?, type: TypeReference<*>?): Any? {
    if (type == null) return null
    if (type.type == String::class.java) return body
    val parsed = JacksonMapper.parseJson(body, type)
    if (parsed is Validated && !parsed.isValid) throw IOException("Validation failed for ${parsed.javaClass.simpleName}")
    return parsed
}
