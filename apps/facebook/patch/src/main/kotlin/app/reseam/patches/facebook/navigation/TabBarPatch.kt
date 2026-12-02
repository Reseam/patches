// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.facebook.navigation

import app.reseam.facebook.navigation.bindings.Tabs
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.facebook.core.FACEBOOK
import app.reseam.patches.facebook.core.IMMUTABLE_LIST

// Every tab bar Facebook builds goes through this config, which holds its tabs and the one it opens on.
val tabBar = patch {
    compatibleWith(FACEBOOK)

    execute {
        navigationConfigInit.before { param(0).assign(Tabs.arrange(param(0))) }
        navigationConfigInit.after {
            thisObject.set(startTab, Tabs.startIndex(thisObject.field(tabList), thisObject.field(startTab)))
        }
    }
}

private val navigationConfig = klass("com.facebook.navigation.tabbar.state.model.NavigationConfig")

private val navigationConfigInit = method("navigationConfigInit") {
    inClass(navigationConfig)
    name("<init>")
    params(IMMUTABLE_LIST, Type.Boolean, Type.Boolean)
}

private val tabList = navigationConfig.fieldOfType(IMMUTABLE_LIST)

private val startTab = navigationConfig.fieldOfType(Type.Int)
