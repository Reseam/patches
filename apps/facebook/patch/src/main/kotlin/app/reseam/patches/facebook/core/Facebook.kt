// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.core

import app.reseam.patch.CompatiblePackage
import app.reseam.patch.invoke

const val FACEBOOK_PACKAGE = "com.facebook.katana"

val FACEBOOK: CompatiblePackage = FACEBOOK_PACKAGE("583.0.0.39.55")

const val FEED_UNIT_EDGE = "com.facebook.graphql.model.GraphQLFeedUnitEdge"
const val FEED_STORY_CATEGORY = "com.crossapp.graphql.facebook.enums.GraphQLFeedStoryCategory"
const val IMMUTABLE_LIST = "com.google.common.collect.ImmutableList"
const val IMMUTABLE_LIST_BUILDER = "com.google.common.collect.ImmutableList\$Builder"
const val FB_USER_SESSION = "com.facebook.auth.usersession.FbUserSession"
const val GRAPHQL_STORY = "com.facebook.graphql.model.GraphQLStory"
const val STORY_CARD = "com.facebook.stories.model.StoryCard"
const val PLAYER_ORIGIN = "com.facebook.video.common.playerorigin.PlayerOrigin"
