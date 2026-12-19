// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.core

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.ref
import app.reseam.patch.fieldTarget
import app.reseam.patch.method

/** X's design system colors for the current theme, read from the composition like X's own screens read them. */
internal object XColors {
    private val toString = method("xColorsToString") {
        name("toString")
        stringsStartingWith("XColors(")
    }

    val colors = classTarget("xColors") { toString.method.classDef }

    val current = method("currentXColors") {
        params(COMPOSER)
        returns(colors.descriptor)
    }

    val backgroundPrimary = labelled("backgroundPrimary")
    val backgroundSheets = labelled("backgroundSheets")
    val backgroundSecondary = labelled("backgroundSecondary")
    val foregroundPrimary = labelled("foregroundPrimary")
    val foregroundSecondary = labelled("foregroundSecondary")
    val foregroundInverted = labelled("foregroundInverted")
    val foregroundBrand = labelled("foregroundBrand")
    val borderNormal = labelled("borderNormal")
    val buttonPrimary = labelled("buttonPrimary")
    val isLight = fieldTarget("xColors.isLight") {
        colors.classDef.instanceFields.single { it.fieldType == Type.Boolean }.ref
    }

    private fun labelled(name: String) = fieldTarget("xColors.$name") {
        fieldsByLabel(toString)[name] ?: error("XColors has no $name")
    }
}
