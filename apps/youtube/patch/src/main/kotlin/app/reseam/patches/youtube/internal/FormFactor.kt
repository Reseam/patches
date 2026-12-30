// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package app.reseam.patches.youtube.internal

import app.reseam.patch.Type
import app.reseam.patch.dex.Opcode
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point

private val formFactorEnum = klass("formFactorEnum") {
    strings("AUTOMOTIVE_FORM_FACTOR")
}

// The class that assembles the client info the app sends with every request.
private val clientInfoProvider = klass("clientInfoProvider") {
    strings("Failed to read the client side experiments map from the disk")
}

// It builds one client info; the time zone is what separates it from the class's other getters.
private val sentClientInfo = method("sentClientInfo") {
    inClass(clientInfoProvider)
    params()
    calls { owner("Ljava/util/TimeZone;"); name("getDefault") }
}

/** The kind of device the app reports, as the number the server knows it by. */
internal val formFactorValue = sentClientInfo.point { field { owner(formFactorEnum.descriptor); type(Type.Int) } }

internal val formFactorField = formFactorValue.next { opcode(Opcode.IPUT) }.field()
