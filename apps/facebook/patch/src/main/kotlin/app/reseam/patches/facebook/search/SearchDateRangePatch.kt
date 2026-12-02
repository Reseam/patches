// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.search

import app.reseam.facebook.search.bindings.DateRange
import app.reseam.facebook.settings.FacebookStrings
import app.reseam.facebook.settings.SearchSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.dex.Opcode
import app.reseam.patch.enumConstant
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.settings.section
import app.reseam.patches.facebook.FacebookPatchStrings
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FacebookSettingsPages
import app.reseam.patches.facebook.core.facebookSettings
import app.reseam.patches.facebook.core.signatureCheck

// Facebook ships a month range picker but gives Date posted a list. The tap opens the picker when the filter
// reads as one, the results sheet hands it no callback, and the bottom-sheet flag is off.
val searchDateRange = patch(FacebookPatchStrings.searchDateRange) {
    description(FacebookPatchStrings.searchDateRangeDescription)
    compatibleWith(FACEBOOK)
    dependsOn(signatureCheck)
    settings(facebookSettings, section(FacebookSettingsPages.Profile, FacebookStrings.sectionSearch, SearchSettings.dateRange))

    execute {
        kindReads.all.first()
            .previous { field { owner(filterTap.owner) } }
            .captureAs("callback")
            .next { invokeInterface { returns(filterKind.descriptor) } }
            .captureArgumentAs("filter", 0)
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .after { whenTrue(DateRange.opensPicker(capture("filter"))) { capture("callback").assign(nullObject) } }
        val kind = kindReads.all.last()
            .captureArgumentAs("filter", 0)
            .next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("kind")
        kind.after { whenTrue(DateRange.opensPicker(capture("filter"))) { capture("kind").assign(staticField(datePicker)) } }
        kind.next { invokeStatic { returns(Type.Boolean); hasParam(Type.Long) } }
            .next { opcode(Opcode.MOVE_RESULT) }
            .captureAs("sheet")
            .after { whenTrue(DateRange.opensPicker(capture("filter"))) { capture("sheet").assign(bool(false)) } }
    }
}

private val filterTap = method("searchFilterTap") {
    inClass(klass("searchFilterMenu") { strings("SearchFilterHomeMenuComponentSpec") })
    paramCount(2)
    returns(Type.Object)
}

private val filterKind = klass("searchFilterKind") { enumConstants("WATCH_SERP_TAB", "REDIRECT_FILTER") }

private val datePicker = filterKind.enumConstant("DATE_RANGE_PICKER")

private val kindReads = filterTap.points("searchFilterKindReads") { invokeInterface { returns(filterKind.descriptor) } }
