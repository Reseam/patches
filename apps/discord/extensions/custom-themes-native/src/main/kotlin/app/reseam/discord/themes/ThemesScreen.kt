// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.discord.themes

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import app.reseam.bundle.ReseamPatches
import app.reseam.discord.settings.DiscordStrings
import app.reseam.runtime.ui.Icons
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.ListScreen

internal class ThemesScreen(private val activity: Activity, private val library: ThemeLibrary) {
    private val ui = ReseamPatches.bundle().ui(activity)
    private val palette = DiscordPalette.of(activity)
    private val screen = ui.listScreen(DiscordStrings.themes, DiscordStrings.searchThemes)

    fun show() {
        showThemes()
        screen.show()
    }

    private fun showThemes() {
        // Null is Discord's own theme.
        screen.clear().group(null, listOf(null) + library.themes, object : ListScreen.Rows<LibraryTheme?> {
            override fun text(entry: LibraryTheme?) = entry?.document?.name ?: DiscordStrings.discordTheme

            override fun bind(entry: LibraryTheme?, row: ListItem) {
                row.title(text(entry)).supporting(summary(entry)).trailing(trailing(entry)).onClick {
                    library.apply(entry?.id)
                    screen.refresh()
                }
                entry?.let { row.icon(swatch(it.document)) }
            }
        })
        screen.group(
            null,
            listOf(
                ui.listItem(DiscordStrings.newTheme).icon(Icons.PLUS).onClick { create() },
                ui.listItem(DiscordStrings.importTheme).icon(Icons.DOWNLOAD).supporting(DiscordStrings.importThemeSummary).onClick { import() },
            ),
        )
    }

    private fun summary(theme: LibraryTheme?): String {
        val about = when {
            theme == null -> listOf(DiscordStrings.discordThemeSummary)
            theme.builtIn -> listOf(theme.document.base.label, DiscordStrings.builtInTheme)
            else -> listOfNotNull(theme.document.base.label, theme.document.author)
        }
        return (listOfNotNull(DiscordStrings.themeInUse.takeIf { theme?.id == library.applied }) + about).joinToString(" · ")
    }

    private fun swatch(theme: ThemeDocument) = swatch(palette.themed(theme.base.surface, theme), palette.themed(BRAND_COLOR, theme))

    private fun trailing(theme: LibraryTheme?): View = LinearLayout(activity).apply {
        gravity = Gravity.CENTER_VERTICAL
        // As wide as the options button, so both sit in the same columns on every row.
        if (theme?.id == library.applied) {
            addView(ui.icon(Icons.CHECK, ICON_SIZE, ui.colors.primary).apply { scaleType = ImageView.ScaleType.CENTER }, LinearLayout.LayoutParams(ui.px(TOUCH_TARGET), ui.px(TOUCH_TARGET)))
        }
        theme?.let { addView(ui.iconButton(MORE, ui.colors.onSurfaceVariant, DiscordStrings.themeOptions(it.document.name)) { _ -> options(it) }) }
    }

    private fun options(theme: LibraryTheme) {
        val document = theme.document
        val options = listOfNotNull(
            (DiscordStrings.editTheme to { edit(theme) }).takeUnless { theme.builtIn },
            DiscordStrings.duplicateTheme to { edit(library.add(document.duplicate(DiscordStrings.themeCopy(document.name)))) },
            DiscordStrings.shareTheme to { activity.shareThemeFile(document.fileName, document.json.toString(2), DiscordStrings.shareTheme) },
            (DiscordStrings.deleteTheme to { confirmDelete(theme) }).takeUnless { theme.builtIn },
        )
        ui.dialog().title(document.name).choices(options.map { it.first }.toTypedArray(), -1) { options[it].second() }.show()
    }

    private fun create() = edit(library.add(ThemeDocument.new(DiscordStrings.newTheme, library.appliedDocument?.base ?: ThemeBase.DARKER)))

    private fun edit(theme: LibraryTheme) {
        showThemes()
        ThemeEditor(ui, palette, library, theme).show(closed = ::showThemes)
    }

    private fun confirmDelete(theme: LibraryTheme) {
        ui.dialog().title(DiscordStrings.deleteThemeQuestion(theme.document.name))
            .dismissAction(DiscordStrings.themeCancel)
            .action(DiscordStrings.deleteTheme) {
                library.delete(theme)
                showThemes()
            }
            .show()
    }

    private fun import() = pickTheme(activity) { document ->
        library.apply(library.add(document).id)
        showThemes()
    }
}

private const val ICON_SIZE = 24
private const val TOUCH_TARGET = 48f
