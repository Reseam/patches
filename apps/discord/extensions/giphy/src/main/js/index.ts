// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { NativeModules } from "react-native";

interface GifRequest {
    url: string;
    query: { q: string; limit: number; locale: string };
}

interface Gif {
    id?: string;
}

const giphy = NativeModules.ReseamGiphy;

const SEARCH = "/gifs/search";
const TRENDING = "/gifs/trending-gifs";

export function listsGifs(request: GifRequest) {
    return request.url === SEARCH || request.url === TRENDING;
}

// Discord reports the id of a GIF you send to its own provider, and skips one without an id.
export async function makeRequest(_method: string, request: GifRequest) {
    const { q, limit, locale } = request.query;
    const found = await (request.url === SEARCH ? giphy.search(q, limit, locale) : giphy.trending(limit, locale));
    const gifs: Gif[] = JSON.parse(found as string);
    return { ok: true, status: 200, body: gifs.map(({ id, ...gif }) => gif) };
}

export function getSearchPlaceholder(placeholder: string) {
    return placeholder.replace("Klipy", "GIPHY");
}
