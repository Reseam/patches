// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.ClassTarget
import app.reseam.patch.Type
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.stringValue

// X's servers store its queries, each under a 22-character id that the query's class returns.
private const val RETURN_A_CONSTANT = 2
private val STORED_QUERY_ID = Regex("[A-Za-z0-9_-]{22}")

internal fun storedQueryId(query: ClassTarget): String =
    query.classDef.virtualMethods
        .filter { it.returnType == Type.String && it.instructionCount == RETURN_A_CONSTANT }
        .mapNotNull { it.instructions.first().stringValue }
        .single(STORED_QUERY_ID::matches)
