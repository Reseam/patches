// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

package com.discord.nativeapp.leyline.bridge;

public final class WasmRuntime {
    public static native boolean nativeDispatch(long handle, byte[] frame);
}
