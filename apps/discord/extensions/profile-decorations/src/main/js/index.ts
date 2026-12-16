// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import useProfileEffect from "discord:modules/collectibles/profile_effects/useProfileEffect.tsx";

export function getNameplateAssets(assets: { staticImageUrl: string; animatedImageUrl: string }) {
    return { ...assets, animatedImageUrl: assets.staticImageUrl };
}

// Discord draws a thumbnail as one still image, here the one it has for reduced motion.
export function WrappedProfileEffect(props: { skuId?: string; useThumbnail?: boolean }) {
    const effect = useProfileEffect(props.skuId);
    return props.useThumbnail ? props : { ...props, useThumbnail: true, thumbnailUrlOverride: effect?.reducedMotionSrc };
}
