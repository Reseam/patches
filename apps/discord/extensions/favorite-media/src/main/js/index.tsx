// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import type { ReactElement } from "react";
import Tokens from "discord:../discord_common/js/packages/tokens/native.tsx";
import { GIFType } from "discord:../discord_common/js/packages/protos/discord_protos/discord_users/v1/frecency_user_settings.tsx";
import { addFavoriteGIF, gifUrlKey, removeFavoriteGIF } from "discord:actions/GIFPickerActionCreators.tsx";
import { GifIcon } from "discord:design/components/Icon/native/redesign/generated/GifIcon.tsx";
import { StarIcon } from "discord:design/components/Icon/native/redesign/generated/StarIcon.tsx";
import { StarOutlineIcon } from "discord:design/components/Icon/native/redesign/generated/StarOutlineIcon.tsx";
import { intl, t } from "discord:intl/index.native.tsx";
import { useIsFavoriteGIF } from "discord:modules/gif_picker/FavoriteGIFHooks.tsx";
import MediaViewerOverlayButton from "discord:modules/media_viewer/native/components/overlay/MediaViewerOverlayButton.tsx";
import Toasts from "discord:modules/toast/native/ToastActionCreators.tsx";

interface MediaSource {
    uri: string;
    sourceURI?: string;
    videoURI?: string;
    width: number;
    height: number;
    embedProviderName?: string;
}

function FavoriteMediaButton({ source }: { source: MediaSource }) {
    const src = source.videoURI ?? source.uri;
    const url = source.sourceURI ?? src;
    const favorite = useIsFavoriteGIF(gifUrlKey(url));
    const onPress = () => {
        if (favorite) {
            removeFavoriteGIF(url);
            Toasts.open("REMOVED_FROM_FAVORITES", { text: intl.string(t.in1rga), icon: GifIcon });
        } else {
            const format = source.videoURI == null ? GIFType.IMAGE : GIFType.VIDEO;
            addFavoriteGIF({ url, src, width: source.width, height: source.height, format });
            Toasts.open("ADDED_TO_FAVORITES", { text: intl.string(t.okQonm), icon: GifIcon });
        }
    };
    return (
        <MediaViewerOverlayButton
            accessibilityLabel={intl.string(favorite ? t["5/NS74"] : t.nIH0v8)}
            onPress={onPress}
            icon={
                favorite ? (
                    <StarIcon color={Tokens.unsafe_rawColors.YELLOW_300} size="md" />
                ) : (
                    <StarOutlineIcon color="interactive-text-default" size="md" />
                )
            }
        />
    );
}

// A provider's embed, such as a YouTube video, is a page rather than a file to keep.
export function GIFFavButton(props: { source: MediaSource }, button: ReactElement | null) {
    if (button !== null || props.source.embedProviderName != null) return button;
    return <FavoriteMediaButton source={props.source} />;
}
