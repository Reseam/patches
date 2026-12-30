// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.tiktok.profile

import app.reseam.patch.Type
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.proto
import app.reseam.patch.settings.gate
import app.reseam.patch.settings.section
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.patches.tiktok.core.BOXED_BOOLEAN
import app.reseam.patches.tiktok.core.TIKTOK
import app.reseam.patches.tiktok.core.TikTokSettingsPages
import app.reseam.patches.tiktok.core.boxed
import app.reseam.patches.tiktok.core.tiktokSettings
import app.reseam.tiktok.settings.InterfaceSettings
import app.reseam.tiktok.settings.TikTokStrings

private const val PROFILE = "com.ss.android.ugc.profile"
private const val SUGGESTION_SWITCHES =
    "com.ss.android.ugc.aweme.relation.experiment.RecUserReverseConfig"

// TikTok's switches in the order its constructor takes them, and whether each one is about profiles.
private val SWITCHES =
    mapOf(
        "disableInboxFirstPage" to false,
        "disableInboxActivities" to false,
        "disableOthersHomePageSuggestedList" to true,
        "disablePersonalHomePageSuggestedList" to true,
        "disablePersonalHomePageFollowing" to true,
        "disablePersonalHomePageFriends" to true,
        "disableFYPRecUserPopup" to false,
        "disableInboxProfileRecUserPopup" to false,
    )

// Find friends on your own profile, and the arrow beside Follow on other profiles.
private val SUGGESTION_BUTTONS = listOf("cta_add_friends", "cta_recommend_button")

val hideProfileSuggestions =
    patch(TikTokPatchStrings.hideProfileSuggestions) {
        description(TikTokPatchStrings.hideProfileSuggestionsDescription)
        compatibleWith(TIKTOK)
        settings(
            tiktokSettings,
            section(
                TikTokSettingsPages.SearchAndApp,
                TikTokStrings.sectionProfile,
                InterfaceSettings.hideProfileSuggestions,
            ),
        )

        execute {
            gate(InterfaceSettings.hideProfileSuggestions) {
                suggestionSwitches.after {
                    val disabled = boxed(true)
                    val values =
                        SWITCHES.map { (name, aboutProfiles) ->
                            if (aboutProfiles) disabled else result.field(switches.field(name))
                        }
                    val constructor = proto(Type.Void, *Array(SWITCHES.size) { BOXED_BOOLEAN })
                    returnValue(
                        newInstance(SUGGESTION_SWITCHES, constructor, *values.toTypedArray())
                    )
                }
                addProfileButton.before {
                    val equals = proto(Type.Boolean, Type.Object)
                    SUGGESTION_BUTTONS.forEach {
                        val isButton =
                            string(it).callVirtual(Type.String, "equals", equals, param(1))
                        whenTrue(isButton) { returnVoid() }
                    }
                }
                navBarItemEnabled.before {
                    whenInstanceOf(thisObject, addFriendsItem.descriptor) { returnFalse() }
                }
                ownSuggestionCards.before { returnVoid() }
            }
        }
    }

private val switches = klass(SUGGESTION_SWITCHES)

private val suggestionSwitches =
    method("suggestionSwitches") {
        returns(SUGGESTION_SWITCHES)
        strings("disable_user_recommend")
    }

private val profileButtons =
    method("profileButtons") {
        strings("cta_recommend_button", "cta_base_item")
        returns(Type.Object)
    }

private val addProfileButton =
    method("addProfileButton") {
        flags(AccessFlags.STATIC)
        param(0, "$PROFILE.platform.business.header.business.cta.assemble.ProfileHeaderCTAComponent")
        param(1, Type.String)
        calledBy(profileButtons)
    }

private val navBarItemEnabled =
    method("navBarItemEnabled") {
        inClass(klass("$PROFILE.platform.standard.protocol.ProfilePlatformProtocol"))
        params()
        returns(Type.Boolean)
        opcode(Opcode.INSTANCE_OF, Opcode.XOR_INT_LIT8)
    }

private val addFriendsItem =
    klass("$PROFILE.business.ur.platform.addfriends.ProfileNavbarAddFriendProtocol")

private val ownSuggestionCards =
    klass("$PROFILE.business.ur.platform.HeaderRecommendUserCardMineComponent")
        .method("onCreate")
        .point {
            invokeStatic {
                returns("com.ss.android.ugc.aweme.relation.experiment.RecUserReverseMUFConfig")
            }
        }
