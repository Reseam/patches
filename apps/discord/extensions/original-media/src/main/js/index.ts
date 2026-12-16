// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { getEffectiveUploadLimit } from "discord:modules/media_uploads/UploadLimits.tsx";
import { maxFileSize } from "discord:utils/FileUtils.tsx";
import { getFileSize, mediaManager as runMediaManager } from "discord:utils/native/UploadUtils.tsx";

interface MediaOptions {
    allowOptimization?: boolean;
    skipVideoTranscode?: boolean;
}

export function asksToCompress(options: MediaOptions | null) {
    return options?.allowOptimization === true || options?.skipVideoTranscode === false;
}

// Nitro accounts can pick files over their limit, which Discord counts on compressing. Compressing is the
// native default, so leaving both options out asks for it without coming back here.
export async function mediaManager(method: unknown, uri: string, options: MediaOptions) {
    const { allowOptimization, skipVideoTranscode, ...compressed } = options;
    const original = { ...compressed, allowOptimization: false, skipVideoTranscode: true };
    const fits = (await getFileSize(uri)) <= getEffectiveUploadLimit(maxFileSize());
    return runMediaManager(method, uri, fits ? original : compressed);
}
