// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.feed

import app.reseam.facebook.feed.bindings.FeedFilter
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.proto
import app.reseam.patch.settings.ToggleSetting
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.FEED_STORY_CATEGORY
import app.reseam.patches.facebook.core.FEED_UNIT_EDGE
import app.reseam.patches.facebook.core.IMMUTABLE_LIST_BUILDER

val feedFilter = patch {
    compatibleWith(FACEBOOK)

    execute {
        FeedFilter.category.implement { returnValue(param(0).cast(FEED_UNIT_EDGE).call(edgeCategory)) }
        FeedFilter.typeName.implement {
            val unit = param(0).cast(FEED_UNIT_EDGE).call(edgeUnit)
            whenNull(unit) { returnNull() }
            returnValue(unit.callInterface(edgeUnit.returnType, "getTypeName", proto(Type.String)))
        }
        FeedFilter.isRecommendation.implement { returnValue(call(isRecommendedEdge, param(0).cast(FEED_UNIT_EDGE))) }

        feedFunnel.before {
            whenTrue(FeedFilter.hides(paramOfType(FEED_UNIT_EDGE))) { returnFalse() }
        }
    }
}

/** Feed edges [setting] hides, by their GraphQLFeedStoryCategory name or their feed unit's type name. */
class FeedRule(val setting: ToggleSetting, val categories: List<String> = emptyList(), val types: List<String> = emptyList())

/** Hides the feed edges each of [rules] matches while its setting is on. Requires [feedFilter]. */
fun PatchRuntime.hideInFeed(vararg rules: FeedRule) = appEntry {
    rules.forEach { rule ->
        val key = string(rule.setting.key)
        val default = bool(rule.setting.default)
        rule.categories.forEach { FeedFilter.hideCategory(string(it), key, default) }
        rule.types.forEach { FeedFilter.hideType(string(it), key, default) }
    }
}

// Also reached directly by the batch add, which skips addNewEdgeToCollection.
private val feedFunnel = method("feedFunnel") {
    strings("Story added to FUC")
    hasParam(FEED_UNIT_EDGE)
    hasParam(IMMUTABLE_LIST_BUILDER)
    returns(Type.Boolean)
}

private val edgeCategory = method("edgeCategory") {
    inClass(klass(FEED_UNIT_EDGE))
    params()
    returns(FEED_STORY_CATEGORY)
}

// Inflates the unit when the edge hasn't yet, asking its plain getter first.
internal val edgeUnit = method("edgeUnit") {
    inClass(klass(FEED_UNIT_EDGE))
    params()
    calls { owner(FEED_UNIT_EDGE); params() }
}

// Facebook's own check for a story it recommends.
private val isRecommendedEdge = method("isRecommendedEdge") {
    flags(AccessFlags.STATIC)
    params(FEED_UNIT_EDGE)
    returns(Type.Boolean)
    literals("is_in_feed_recommendation_story".hashCode().toLong())
}
