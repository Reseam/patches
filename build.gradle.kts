// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import java.net.URI
import java.security.MessageDigest

val lameUrl = "https://deb.debian.org/debian/pool/main/l/lame/lame_3.100.orig.tar.gz"
val lameSha256 = "ddfe36cab873794038ae2c1210557ad34857a4b6bdc515785d1da9e175b1da1e"
val lameArchive = layout.buildDirectory.file("lame/lame.tar.gz")
val nativeApi = 21
val abiTargets =
    mapOf(
        "arm64-v8a" to "aarch64-linux-android",
        "armeabi-v7a" to "armv7a-linux-androideabi",
        "x86" to "i686-linux-android",
        "x86_64" to "x86_64-linux-android",
    )

fun downloadTask(name: String, url: String, sha256: String, output: Provider<RegularFile>) =
    tasks.register(name) {
        inputs.property("url", url)
        inputs.property("sha256", sha256)
        outputs.file(output)
        doLast {
            val bytes = URI(url).toURL().readBytes()
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            check(digest == sha256) { "$url has SHA-256 $digest, expected $sha256" }
            output.get().asFile.writeBytes(bytes)
        }
    }

val downloadLame = downloadTask("downloadLame", lameUrl, lameSha256, lameArchive)

val lameSource by tasks.registering(Sync::class) {
    dependsOn(downloadLame)
    from(tarTree(lameArchive)) { eachFile { path = path.substringAfter('/') } }
    includeEmptyDirs = false
    into(layout.buildDirectory.dir("lame/source"))
}

// The NDK's clang, which builds for every ABI with --target.
val clang =
    providers.environmentVariable("ANDROID_NDK_HOME")
        .orElse(
            providers.environmentVariable("ANDROID_HOME").orElse(providers.environmentVariable("ANDROID_SDK_ROOT")).map { sdk ->
                val newest = file("$sdk/ndk").listFiles().orEmpty().maxByOrNull { ndk ->
                    ndk.name.split('.').joinToString("") { it.padStart(10, '0') }
                }
                checkNotNull(newest) { "No NDK in $sdk/ndk" }.path
            }
        )
        .map { ndk ->
            val os = System.getProperty("os.name").lowercase()
            val host = if ("windows" in os) "windows-x86_64" else if ("mac" in os) "darwin-x86_64" else "linux-x86_64"
            "$ndk/toolchains/llvm/prebuilt/$host/bin/clang" + if ("windows" in os) ".exe" else ""
        }

val mp3Wrapper = file("shared/youtube-save-to-device/src/main/c/mp3_encoder.c")

// LAME and its JNI wrapper, one library per ABI, at lib/<abi>/ in each task's output folder.
val mp3Encoders =
    abiTargets.map { (abi, target) ->
        tasks.register<Exec>("mp3Encoder-$abi") {
            val lame = layout.buildDirectory.dir("lame/source")
            val output = layout.buildDirectory.dir("native/$abi")
            val library = output.map { it.file("lib/$abi/libreseam_mp3.so").asFile }
            inputs.files(lameSource, mp3Wrapper)
            outputs.dir(output)
            argumentProviders.add(
                CommandLineArgumentProvider {
                    val source = lame.get().asFile
                    val lameFiles = source.resolve("libmp3lame").listFiles { file -> file.extension == "c" }.orEmpty()
                    listOf(
                        "--target=$target$nativeApi",
                        "-O3",
                        "-w",
                        "-fPIC",
                        "-shared",
                        "-fvisibility=hidden",
                        "-ffunction-sections",
                        "-fdata-sections",
                        "-DSTDC_HEADERS",
                        "-DHAVE_STDINT_H",
                        "-Dieee754_float32_t=float",
                        "-I${source.resolve("include")}",
                        "-I${source.resolve("libmp3lame")}",
                        "-Wl,--gc-sections",
                        "-Wl,--no-undefined",
                        "-s",
                        "-o",
                        library.get().path,
                        mp3Wrapper.path,
                    ) + lameFiles.map { it.path }.sorted() + "-lm"
                }
            )
            doFirst {
                executable(clang.get())
                library.get().parentFile.mkdirs()
            }
        }
    }

val keyringVersion = "1.2.0"
val keyringSha256 = "c5bf480cfb0dce1405c27ed7b3c62da8be5e97b23e07131c272a1279e46b8675"
val localKeyring = providers.gradleProperty("reseam.keyringApk")
val keyringApk =
    if (localKeyring.isPresent)
        tasks.register<Copy>("localKeyring") {
            from(localKeyring)
            rename { "keyring.apk" }
            into(layout.buildDirectory.dir("keyring"))
        }
    else
        downloadTask(
            "downloadKeyring",
            "https://cdn.reseam.app/keyring/v$keyringVersion/reseam-keyring.apk",
            keyringSha256,
            layout.buildDirectory.file("keyring/keyring.apk"),
        )

reseamBundle {
    resources.from(mp3Encoders, keyringApk)
}
