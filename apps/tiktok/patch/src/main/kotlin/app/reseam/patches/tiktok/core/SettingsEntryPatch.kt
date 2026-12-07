// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:Suppress("unused")

package app.reseam.patches.tiktok.core

import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.literal
import app.reseam.patch.patch
import app.reseam.patches.tiktok.TikTokPatchStrings
import app.reseam.tiktok.entry.bindings.ProfileGear

val settingsGear =
    patch(TikTokPatchStrings.settingsGear) {
        description(TikTokPatchStrings.settingsGearDescription)
        compatibleWith(TIKTOK)
        dependsOn(tiktokSettings)

        execute {
            val gear = resources.id("raw", "icon_gear")?.toInt() ?: error("raw/icon_gear missing")
            val menuButton =
                signedOutMenuId.instruction.literal
                    ?: error("No menu button id before the settings route")

            signedOutProfileViewCreated.after {
                val button =
                    param(0)
                        .callVirtual(
                            "android.view.View",
                            "findViewById",
                            "(I)Landroid/view/View;",
                            int(menuButton.toInt()),
                        )
                call(ProfileGear.attach, button, int(gear))
            }
            log.info(
                "Settings gear: ${signedOutProfileViewCreated.descriptor} adds the gear before the menu button ${menuButton.toInt()}."
            )

            // The nav bar's action classes and the dark mode check are obfuscated, so the extension
            // reaches them through these bodies rather than through reflection at runtime.
            ProfileGear.actionKey.implement {
                returnValue(param(0).cast(navAction.descriptor).field(navActionKey))
            }
            ProfileGear.actionView.implement {
                whenInstanceOf(param(0), viewAction.descriptor) {
                    returnValue(param(0).cast(viewAction.descriptor).field(viewActionView))
                }
                returnNull()
            }
            ProfileGear.viewAction.implement {
                val action = newInstance(viewAction.descriptor)
                action.cast(navAction.descriptor).set(navActionKey, param(0))
                action.set(viewActionView, param(1))
                action.set(viewActionKeepsParams, bool(true))
                returnValue(action)
            }
            log.info(
                "Settings gear: the extension reads and builds nav bar actions ${navAction.descriptor} and ${viewAction.descriptor}."
            )

            ProfileGear.isDarkMode.implement {
                returnValue(call(isDarkMode, param(0)))
            }
            log.info("Settings gear: the gear follows the theme from ${isDarkMode.descriptor}.")

            setNavActions.before {
                val actions = param(0)
                call(
                    ProfileGear.addToNavActions,
                    thisObject,
                    actions.field(navActionList(0)),
                    actions.field(navActionList(1)),
                    int(gear),
                )
            }
            log.info(
                "Settings gear: ${setNavActions.descriptor} adds the gear before the signed-in profile's menu button."
            )
        }
    }
