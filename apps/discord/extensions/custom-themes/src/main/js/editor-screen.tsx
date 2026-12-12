// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { useEffect, useState, useSyncExternalStore } from "react";
import { FlatList } from "react-native";
import { showSimpleActionSheet, TableRow } from "discord:design/native.tsx";
import { type Color, formatColor } from "./color";
import { EditorHeader } from "./editor-header";
import { ColorSample, type Navigation, pickColor, useStyles } from "./screen-parts";
import { findTheme, librarySnapshot, setPreview, subscribe, updateTheme, withoutKey } from "./store";
import type { ThemeEntry } from "./theme";
import { compiledColors, semanticTokens } from "./tokens";

function tokenLabel(token: string): string {
    const [first = "", ...rest] = token.toLowerCase().split("_");
    return [first.charAt(0).toUpperCase() + first.slice(1), ...rest].join(" ");
}

function TokenRow({ entry, token, color, start, end }: { entry: ThemeEntry; token: string; color: Color; start: boolean; end: boolean }) {
    const { theme } = entry;
    const edited = token in theme.semantic;
    const setColor = (picked: Color) => updateTheme(entry.id, { ...theme, semantic: { ...theme.semantic, [token]: picked } });
    const reset = () => updateTheme(entry.id, { ...theme, semantic: withoutKey(theme.semantic, token) });
    const onPress = entry.builtIn
        ? undefined
        : () => {
              if (!edited) return pickColor(color, setColor);
              showSimpleActionSheet({
                  key: "ReseamThemeColor",
                  header: { title: tokenLabel(token), subtitle: token },
                  options: [
                      { label: "Pick a color", onPress: () => pickColor(color, setColor) },
                      { label: "Use the palette's color", onPress: reset },
                  ],
              });
          };
    return (
        <TableRow
            label={tokenLabel(token)}
            subLabel={edited ? `${formatColor(color)} · Edited` : formatColor(color)}
            trailing={<ColorSample color={color} />}
            start={start}
            end={end}
            onPress={onPress}
        />
    );
}

export function ThemeEditorScreen({ navigation, route }: { navigation: Navigation; route: { params: { themeId: string } } }) {
    const styles = useStyles();
    useSyncExternalStore(subscribe, librarySnapshot);
    const [search, setSearch] = useState("");
    const entry = findTheme(route.params.themeId);
    useEffect(() => {
        if (entry === null) navigation.goBack();
    }, [entry === null]);
    useEffect(() => setPreview(entry), [entry]);
    useEffect(() => () => setPreview(null), []);
    if (entry === null) return null;
    const compiled = compiledColors(entry);
    const query = search.trim().toUpperCase().replace(/\s+/g, "_");
    const tokens = Object.keys(compiled)
        .filter(token => token in semanticTokens() && token.includes(query))
        .sort();
    return (
        <FlatList
            contentContainerStyle={styles.screen}
            data={tokens}
            keyExtractor={token => token}
            keyboardShouldPersistTaps="handled"
            ListHeaderComponent={<EditorHeader entry={entry} navigation={navigation} search={search} setSearch={setSearch} />}
            renderItem={({ item, index }) => (
                <TokenRow entry={entry} token={item} color={compiled[item]!} start={index === 0} end={index === tokens.length - 1} />
            )}
        />
    );
}
