// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import app.reseam.discord.settings.DiscordStrings
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.ListScreen
import app.reseam.runtime.ui.Ui

/**
 * Edits [theme] over the theme list, saving each change as it is made. It offers only what Phoenix
 * draws: the RN client's semantic colors and background stay in the theme untouched.
 */
internal class ThemeEditor(private val ui: Ui, private val palette: DiscordPalette, private val library: ThemeLibrary, private var theme: LibraryTheme) {
    /** A row reads the theme each time it shows. */
    private class Row(val title: String, val color: (() -> Int)? = null, val supporting: () -> String, val open: () -> Unit)

    private val rows = object : ListScreen.Rows<Row> {
        override fun text(entry: Row) = "${entry.title} ${entry.supporting()}"

        override fun bind(entry: Row, row: ListItem) {
            row.title(entry.title).supporting(entry.supporting()).onClick { entry.open() }
            entry.color?.let { color -> row.trailing(ui.colorSwatch(SWATCH_SIZE).apply { this.color = color() }) }
        }
    }
    private val preview = ThemePreview(ui, palette)
    private val screen = ui.listScreen(DiscordStrings.editTheme, DiscordStrings.searchColors)
    private val document get() = theme.document

    fun show(closed: Runnable) {
        preview.show(document)
        screen.group(
            null,
            listOfNotNull(
                ui.listItem(null).below(preview),
                ui.listItem(null).supporting(DiscordStrings.themeReactNativeOnly).takeIf { document.hasMoreOnReactNative },
            ),
        )
        screen.group(
            null,
            listOf(
                Row(DiscordStrings.themeName, supporting = { document.name }, open = ::rename),
                Row(DiscordStrings.baseTheme, supporting = { document.base.label }, open = ::chooseBase),
            ),
            rows,
        )
        screen.group(DiscordStrings.palettes, PaletteFamily.entries.map(::paletteRow), rows)
        palette.colors.groupBy { it.family }.toSortedMap().forEach { (family, colors) -> screen.group(DiscordStrings.paletteColors(family.label), colors.map(::colorRow), rows) }
        screen.onDismiss(closed).show()
    }

    private fun paletteRow(family: PaletteFamily): Row {
        val middle = palette.middleOf(family)
        fun color() = document.palettes[family]?.at(MIDDLE_TONE)
        return Row(family.label, { color() ?: middle }, { color()?.let(::formatColor) ?: DiscordStrings.discordColors }) {
            pick(family.label, DiscordStrings.paletteNote, color() ?: middle, middle, DiscordStrings.useDiscordColors) { picked ->
                document.withPalette(family, picked?.let(Palette::fromSeed))
            }
        }
    }

    private fun colorRow(raw: RawColor): Row {
        val title = raw.names.joinToString { name -> name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase) }
        fun edited() = raw.names.any { it in document.raw }
        fun color() = palette.themed(raw.color, document)
        return Row(title, ::color, { formatColor(color()).let { if (edited()) DiscordStrings.editedColor(it) else it } }) {
            pick(title, null, color(), palette.themed(raw.color, document.withRaw(raw, null)), DiscordStrings.usePaletteColor) { picked -> document.withRaw(raw, picked) }
        }
    }

    // [edited] is the theme with the picked color, or with null for the color it has without an edit.
    private fun pick(title: String, note: String?, color: Int, default: Int, reset: String, edited: (Int?) -> ThemeDocument) {
        val shown = ThemePreview(ui, palette).apply { show(document) }
        val picker = ColorPicker(ui, color, default, reset) { shown.show(edited(it)) }
        ui.dialog().title(title).message(note).view(picker.apply { addView(shown, 0) })
            .dismissAction(DiscordStrings.themeCancel)
            .action(DiscordStrings.saveTheme) { if (picker.picked != color) change(edited(picker.picked)) }
            .show()
    }

    private fun rename() {
        val field = ui.textField(DiscordStrings.themeName).text(document.name)
        ui.dialog().title(DiscordStrings.themeName).view(field)
            .dismissAction(DiscordStrings.themeCancel)
            .action(DiscordStrings.saveTheme) { field.text.trim().takeIf(String::isNotEmpty)?.let { change(document.renamed(it)) } }
            .show()
    }

    private fun chooseBase() {
        val bases = ThemeBase.entries
        ui.dialog().title(DiscordStrings.baseTheme).message(DiscordStrings.baseThemeNote)
            .choices(bases.map { it.label }.toTypedArray(), document.base.ordinal) { change(document.basedOn(bases[it])) }
            .show()
    }

    private fun change(document: ThemeDocument) {
        theme = library.update(theme, document)
        preview.show(document)
        screen.refresh()
    }
}

private const val SWATCH_SIZE = 28
