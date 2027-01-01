// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.universal

import app.reseam.fonts.bindings.Fonts
import app.reseam.patch.OptionPath
import app.reseam.patch.appEntry
import app.reseam.patch.patch
import app.reseam.patches.fonts.fontRedirects
import java.nio.ByteBuffer

private const val PACKED_FONT = "reseam-patches/font"
private const val TRUETYPE = 0x00010000
private const val OPENTYPE = 0x4F54544F

val changeFont = patch(UniversalPatchStrings.changeFont) {
    description(UniversalPatchStrings.changeFontDescription)
    dependsOn(fontRedirects)

    val fontFolder = pathOption(
        "font",
        title = UniversalPatchStrings.changeFontFont,
        description = UniversalPatchStrings.changeFontFontDescription,
    )

    execute {
        val folder = options.getOrNull(fontFolder)
        if (folder == null) {
            appEntry { Fonts.useSystemFont(application) }
        } else {
            files.write("assets/$PACKED_FONT", folder.readFont())
            appEntry { Fonts.usePackedFont(application, string(PACKED_FONT)) }
        }
    }
}

private fun OptionPath.readFont(): ByteArray {
    val name = listContents().singleOrNull { it.substringAfterLast('.').lowercase() in setOf("ttf", "otf") }
        ?: error("The font folder $this needs exactly one .ttf or .otf file")
    val font = readFile(name) ?: error("Cannot read $name in the font folder $this")
    require(font.size > Int.SIZE_BYTES && ByteBuffer.wrap(font).int in setOf(TRUETYPE, OPENTYPE)) { "$name is not a font" }
    return font
}
