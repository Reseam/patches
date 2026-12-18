// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.translate

import app.reseam.translate.TranslationKey
import app.reseam.translate.requests
import app.reseam.translate.translate
import app.reseam.x.api.RemoteLookup

/** Translations from each service, cached and batched into as few requests as its limits allow. */
internal object Translations {
    private val lookups = Translator.entries.mapNotNull { translator ->
        translator.service?.let { service ->
            translator to RemoteLookup<TranslationKey, String>(translator.name, { service().requests(it) }, { service().translate(it) })
        }
    }.toMap()

    /** Waits up to [waitMs]; a translation that takes longer is there the next time it is asked for. */
    fun get(translator: Translator, keys: Set<TranslationKey>, waitMs: Long): Map<TranslationKey, String> =
        lookups.getValue(translator).get(keys, waitMs)
}
