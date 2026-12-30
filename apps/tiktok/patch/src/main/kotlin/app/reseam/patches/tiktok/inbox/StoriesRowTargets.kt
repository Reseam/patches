// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.inbox

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patches.tiktok.core.AWEME_PACKAGE

private const val SKYLIGHT = "$AWEME_PACKAGE.inbox.widget.multi.horizontal"

private val rowItem = klass("$SKYLIGHT.SkylightData")

internal val itemData = rowItem.field("customBizData")

internal val itemUser = klass("$SKYLIGHT.CustomBizData").field("user")

// Recommended by TikTok and not followed; false for a missing user.
internal val isSuggested =
    method("isSuggested") {
        flags(AccessFlags.STATIC)
        params("$AWEME_PACKAGE.profile.model.User")
        returns(Type.Boolean)
        calls { name("getAccurateRecType") }
        calls { name("getFollowStatus") }
    }

// Turns an item of the stories row into its cell; null for the types the row does not show.
internal val storiesRowItem =
    method("storiesRowItem") {
        flags(AccessFlags.STATIC)
        params(rowItem.descriptor)
        literals(7, 8)
    }

private val storyItem = klass("$AWEME_PACKAGE.story.inbox.StoryInboxItem")

// The interface of every kind of item that shows a person.
internal val rowPerson =
    classTarget("rowPerson") {
        storyItem.classDef.interfaces.mapNotNull(bytecode::findClass).single { item ->
            item.methods.any { it.name == "getUser" }
        }
    }

internal val rowPersonUser = rowPerson.method("getUser")

// TikTok has two versions of the row.
internal val sortStoriesRow =
    method("sortStoriesRow") {
        param(0, Type.List)
        paramCount(2)
        calls { name("getSkylightSortStrategy") }
    }

internal val mergeStoriesRow =
    method("mergeStoriesRow") {
        strings("SkylightDataPipeline", "process done, sortedSize=")
        returns(Type.List)
    }
