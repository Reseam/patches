// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-FileCopyrightText: 2026 ReVanced contributors
// SPDX-License-Identifier: GPL-3.0-or-later

package app.reseam.youtube.hidelayout

import app.reseam.runtime.Export
import app.reseam.youtube.litho.Card
import app.reseam.youtube.litho.Filter
import app.reseam.youtube.litho.FilterGroup.StringFilterGroup
import app.reseam.youtube.litho.FilterRule
import app.reseam.youtube.litho.LithoComponent

@Export
class LayoutComponentsFilter : Filter() {
    private val filtering = LayoutFiltering()

    init {
        addIdentifierCallbacks(*filtering.groups.identifierGroups)
        addPathCallbacks(*filtering.groups.pathGroups)
        addTreeRewrite(Card.NEW_LOCKUP.tree, ::withoutHiddenCardLines)
    }

    override fun isFiltered(component: LithoComponent, group: StringFilterGroup): Boolean =
        if (group is FilterRule) group.accepts(component)
        else filtering.allowsFeedPath(component.path)
}
