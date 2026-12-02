// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.bundle

import app.reseam.patch.PatchRuntime

private val NATIVE_LIBRARY = Regex("""lib/([^/]+)/[^/]+\.so""")

/**
 * Adds the bundle's `resources/lib/<abi>/lib[name].so` to each APK of the app that has native code for that ABI,
 * uncompressed, so it loads whether or not the app extracts its libraries.
 */
fun PatchRuntime.addNativeLibrary(name: String) {
    val library = "lib$name.so"
    val added =
        files.components().map(files::component).sumOf { apk ->
            val abis = apk.list().mapNotNull { NATIVE_LIBRARY.matchEntire(it)?.groupValues?.get(1) }.toSet()
            abis.forEach { apk.copyStored("resources/lib/$it/$library", "lib/$it/$library") }
            abis.size
        }
    check(added > 0) { "The app has no native code to add $library beside" }
}
