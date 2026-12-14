// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.layout

import app.reseam.patch.Type
import app.reseam.patch.classTarget
import app.reseam.patch.klass
import app.reseam.patch.method

private const val DRAWABLE = "Landroid/graphics/drawable/Drawable;"

private val elementsDrawableOptionsToString = method("elementsDrawableOptionsToString") {
    name("toString")
    stringsStartingWith("ElementsDrawableOptions{")
}

/** Turns an image Glide loaded for an Elements image view into the drawable the view shows. */
internal val elementsImageDrawable = method("elementsImageDrawable") {
    hasParam(elementsDrawableOptionsToString.owner)
    returns(DRAWABLE)
}

/** The image view of the Glide target [elementsImageDrawable] belongs to. */
internal val elementsImageTargetView = method("elementsImageTargetView") {
    inClass(klass(elementsImageDrawable.owner), inherited = true)
    returns("Landroid/view/View;")
    paramCount(0)
}

// The Elements image that drawable is for, which lists a source with a URL for each size.
private val elementsImage = classTarget("elementsImage") {
    bytecode.findClass(elementsImageDrawable.parameterTypes[1]) ?: error("the Elements image class is missing")
}

internal val elementsImageSource = method("elementsImageSource") {
    inClass(elementsImage)
    params(Type.Int)
}

internal val elementsImageSourceUrl = method("elementsImageSourceUrl") {
    inClass(classTarget("elementsImageSourceClass") {
        bytecode.findClass(elementsImageSource.returnType) ?: error("the Elements image source class is missing")
    })
    returns(Type.String)
    paramCount(0)
}

// The source count is the one Int getter the image view's mount reads before walking the sources.
private val elementsImageMount = method("elementsImageMount") {
    calls(method("elementsImageTargetConstructor") {
        inClass(klass(elementsImageDrawable.owner))
        name("<init>")
    })
}

internal val elementsImageSourceCount = method("elementsImageSourceCount") {
    inClass(elementsImage)
    returns(Type.Int)
    paramCount(0)
    calledBy(elementsImageMount)
}
