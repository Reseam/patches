// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.x.translate

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.appEntry
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.onValidate
import app.reseam.patch.settings.section
import app.reseam.patches.x.XPatchStrings
import app.reseam.patches.x.core.COMPOSER
import app.reseam.patches.x.core.FUNCTION0
import app.reseam.patches.x.core.FUNCTION1
import app.reseam.patches.x.core.X
import app.reseam.patches.x.core.XSettingsPages
import app.reseam.patches.x.core.actionType
import app.reseam.patches.x.core.availablePost
import app.reseam.patches.x.core.captureArguments
import app.reseam.patches.x.core.capturedArguments
import app.reseam.patches.x.core.drawableId
import app.reseam.patches.x.core.postHeader
import app.reseam.patches.x.core.postOptionsState
import app.reseam.patches.x.core.singleton
import app.reseam.patches.x.core.stringId
import app.reseam.patches.x.core.unitInstance
import app.reseam.patches.x.core.with
import app.reseam.patches.x.core.xApi
import app.reseam.patches.x.core.xIcon
import app.reseam.patches.x.core.xPosts
import app.reseam.patches.x.core.xSettings
import app.reseam.patches.x.featureswitches.featureSwitchOverrides
import app.reseam.x.compose.bindings.TranslateClick
import app.reseam.x.settings.TranslationSettings
import app.reseam.x.settings.XStrings
import app.reseam.x.translate.bindings.PostTranslations

val translatePosts = patch(XPatchStrings.translatePosts) {
    description(XPatchStrings.translatePostsDescription)
    compatibleWith(X)
    dependsOn(xApi, xPosts, featureSwitchOverrides)
    settings(
        xSettings,
        section(
            XSettingsPages.Grok,
            XStrings.sectionTranslation,
            TranslationSettings.postTranslator,
            TranslationSettings.translationLanguage,
            TranslationSettings.aiTranslatorModel,
            TranslationSettings.aiTranslatorKey,
            TranslationSettings.aiTranslatorAddress,
            TranslationSettings.deeplKey,
            TranslationSettings.libreTranslateAddress,
            TranslationSettings.libreTranslateKey,
        ),
    )

    execute {
        appEntry { PostTranslations.init(application) }
        onValidate(TranslationSettings.translationLanguage) { returnValue(PostTranslations.languageProblem(value)) }
        addTranslateOption()
    }
}


/** Puts Translate first in a post's options sheet, drawn by repeating the call that draws X's own options. */
private fun PatchRuntime.addTranslateOption() {
    val (optionsButton, postHeaders) = postHeader()
    postHeaders.all.forEach { header ->
        header.points { calls(optionsButton) }.forEach {
            captureArgumentAs("options", 0).before { PostTranslations.rememberOptions(capture("options"), paramOfType(availablePost.descriptor)) }
        }
    }
    val translating = stringId("translating").toInt()
    val failed = stringId("translate_tweet_error").toInt()
    val translatedFrom = stringId("translated_from").toInt()
    TranslateClick.invoke.implement {
        thisObject.fieldOfType(FUNCTION1).callInterface(FUNCTION1, "invoke", "(${Type.Object})${Type.Object}", staticField(optionsDismissed))
        PostTranslations.openTranslation(thisObject.fieldOfType(Type.Object), int(translating), int(failed), int(translatedFrom))
        returnValue(staticField(unitInstance))
    }

    val option = method("postOption") {
        literals(stringId("option_report_tweet"))
        hasParam(postOptionsState.descriptor)
    }
    val drawOption = option.point { invokeStatic { hasParam(xIcon.descriptor); hasParam(FUNCTION0); hasParam(Type.String) } }
    val row = drawOption.callee("drawOptionRow")
    val stringResource = option.point { invokeStatic { params(COMPOSER, Type.Int); returns(Type.String) } }.callee("stringResource")
    val label = stringId("translate_tweet_show").toInt()
    val icon = drawableId("ic_vector_globe_stroke")
    drawOption.captureArguments(row).before {
        val options = paramOfType(postOptionsState.descriptor)
        whenTrue(PostTranslations.translatesBefore(options, paramOfType(actionType.descriptor))) {
            val composer = capture("argument${row.parameterTypes.indexOf(COMPOSER)}")
            val arguments = capturedArguments(row)
                .with(row, Type.String, call(stringResource, composer, int(label)))
                .with(row, xIcon.descriptor, newInstance(xIcon.descriptor, "(IZ)V", int(icon), bool(false)))
                .with(row, FUNCTION0, newInstance(TranslateClick.descriptor, "($FUNCTION1${Type.Object})V", paramOfType(FUNCTION1), options))
            call(row, *arguments.toTypedArray())
        }
    }
}

private val optionsDismissed = klass("optionsDismissed") { strings("DidDismissOptionsDialog") }.singleton("optionsDismissed")
