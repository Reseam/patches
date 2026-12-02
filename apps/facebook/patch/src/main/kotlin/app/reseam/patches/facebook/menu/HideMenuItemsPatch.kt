// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.menu

import app.reseam.facebook.menu.bindings.MenuGroups
import app.reseam.facebook.menu.bindings.MenuShortcuts
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.MenuSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.IMMUTABLE_LIST
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.returnEmptySection
import app.reseam.patches.facebook.core.signatureCheck
import app.reseam.patches.facebook.profile.bloksNodeFilter

val hideMenuItems = patch(FacebookPatchStrings.hideMenuItems) {
    description(FacebookPatchStrings.hideMenuItemsDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck, bloksNodeFilter)
    settings(
        facebookSettings,
        section(
            FacebookSettingsPages.Navigation,
            FacebookStrings.sectionMenu,
            MenuSettings.hideMenuPromotions,
            MenuSettings.hideShortcuts,
            MenuSettings.hideHelp,
            MenuSettings.hideCommunityResources,
            MenuSettings.hideCreatePage,
            MenuSettings.hideMetaAiShortcut,
            MenuSettings.keepSettingsExpanded,
        ),
    )

    execute {
        gate(MenuSettings.hideShortcuts) {
            shortcutsSection.before { returnEmptySection(shortcutsSection) }
        }
        listOf(shortcutsSection, shortcutEvents).forEach { method ->
            method.point { field { owner(shortcutsSection.owner); type(IMMUTABLE_LIST) } }
                .captureAs("rows")
                .after { capture("rows").assign(MenuShortcuts.shortcuts(capture("rows"))) }
        }
        nativeGroupCollapsed.after { capture("collapsed").assign(MenuShortcuts.collapsed(capture("group"), capture("collapsed"))) }
        menuGroupSections.forEach {
            before { whenTrue(MenuGroups.hides(paramOfType(menuGroup.descriptor))) { returnVoid() } }
        }
    }
}

private val menuGroup = klass("menuGroup") { strings("netzdg_ranking") }

// Adds the sections of one Menu group, such as Upgrades or Also from Meta.
private val menuGroupSections = methods("menuGroupSections") {
    inClass(klass("menuSections") { strings("community_resources_section_test_key") })
    hasParam(menuGroup.descriptor)
}

// Your shortcuts: the groups, Pages and games you visit often.
private val shortcutsSection = method("shortcutsSection") {
    strings("see_more_section_key")
    paramCount(1)
}

// Taps resolve a row from the same list the section draws, so both reads drop the same rows.
private val shortcutEvents = method("shortcutEvents") {
    inClass(klass(shortcutsSection.owner))
    paramCount(2)
    returns(Type.Object)
}

// A group that folds, such as Settings & privacy: its collapsed flag is read right before its timestamp, then the group.
private val nativeGroupCollapsed = method("nativeGroupSection") { strings("affb_rich_tile_bookmarks_key") }
    .point { field { type(Type.Long) } }
    .previous { field { type(Type.Boolean) } }
    .captureAs("collapsed")
    .next { invokeVirtual { returns(menuGroup.descriptor) } }
    .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
    .captureAs("group")

