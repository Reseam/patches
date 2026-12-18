// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.x.accountlocation

import java.text.Normalizer
import java.util.Locale

private const val REGIONAL_INDICATOR_A = 0x1F1E6
private const val GLOBE = "🌐"
private val DIACRITICS = Regex("\\p{M}+")

// X's names for countries that Android calls something else.
private val otherNames =
    mapOf(
        "brunei darussalam" to "BN",
        "cabo verde" to "CV",
        "congo" to "CG",
        "czech republic" to "CZ",
        "democratic republic of the congo" to "CD",
        "hong kong" to "HK",
        "korea" to "KR",
        "lao people's democratic republic" to "LA",
        "macao" to "MO",
        "macau" to "MO",
        "macedonia" to "MK",
        "palestine" to "PS",
        "republic of korea" to "KR",
        "russian federation" to "RU",
        "syrian arab republic" to "SY",
        "turkey" to "TR",
        "turkiye" to "TR",
        "viet nam" to "VN",
    )

private val countryCodes by lazy {
    Locale.getISOCountries().associateBy { Locale("", it).getDisplayCountry(Locale.ENGLISH).simplified() } + otherNames
}

/** The flag of the country with this English name, or a globe for a region and an unknown name. */
internal fun flagOf(place: String): String =
    countryCodes[place.simplified()]?.map { String(Character.toChars(REGIONAL_INDICATOR_A + (it - 'A'))) }?.joinToString("") ?: GLOBE

/** The name without accents, case, and additions such as "(Burma)" and ", Republic of". */
private fun String.simplified(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(DIACRITICS, "")
        .substringBefore(" (").substringBefore(',')
        .replace("&", "and").replace('’', '\'')
        .lowercase(Locale.ROOT)
