// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { useSyncExternalStore } from "react";
import { ScrollView, View } from "react-native";
import { CheckmarkLargeIcon } from "discord:design/components/Icon/native/redesign/generated/CheckmarkLargeIcon.tsx";
import { PencilIcon } from "discord:design/components/Icon/native/redesign/generated/PencilIcon.tsx";
import { PlusMediumIcon } from "discord:design/components/Icon/native/redesign/generated/PlusMediumIcon.tsx";
import { IconButton, Stack, TableRow, TableRowGroup } from "discord:design/native.tsx";
import { BASE_NAMES, type Navigation, THEME_EDITOR_ROUTE, useStyles } from "./screen-parts";
import { addTheme, allThemes, appliedTheme, applyTheme, librarySnapshot, subscribe } from "./store";
import type { Theme, ThemeEntry } from "./theme";
import { themeSwatch } from "./tokens";

const newTheme = (): Theme => ({
    name: "New theme",
    author: null,
    base: appliedTheme()?.theme.base ?? "darker",
    palettes: {},
    raw: {},
    semantic: {},
    background: null,
});

const themeSummary = (entry: ThemeEntry) =>
    [BASE_NAMES[entry.theme.base], entry.builtIn ? "Built in" : entry.theme.author].filter(Boolean).join(" · ");

function Swatch({ theme }: { theme: Theme }) {
    const styles = useStyles();
    return (
        <View style={styles.swatch}>
            {themeSwatch(theme).map((color, index) => (
                <View key={index} style={[styles.swatchHalf, { backgroundColor: color }]} />
            ))}
        </View>
    );
}

function ThemeTrailing({ applied, onEdit, name }: { applied: boolean; onEdit: (() => void) | null; name: string }) {
    const styles = useStyles();
    return (
        <View style={styles.trailing}>
            {applied ? <TableRow.Icon IconComponent={CheckmarkLargeIcon} /> : null}
            {onEdit === null ? null : (
                <IconButton
                    icon={<PencilIcon size="sm" />}
                    variant="secondary"
                    size="sm"
                    accessibilityLabel={`Edit ${name}`}
                    onPress={onEdit}
                />
            )}
        </View>
    );
}

export function ThemesScreen({ navigation }: { navigation: Navigation }) {
    const styles = useStyles();
    useSyncExternalStore(subscribe, librarySnapshot);
    const applied = appliedTheme();
    const open = (entry: ThemeEntry) => navigation.navigate(THEME_EDITOR_ROUTE, { themeId: entry.id });
    return (
        <ScrollView contentContainerStyle={styles.screen}>
            <Stack spacing={24}>
                <TableRowGroup
                    title="Themes"
                    description="Tap a theme to use it. Themes stay on this phone; share one to send its file."
                >
                    <TableRow
                        label="Discord's theme"
                        subLabel="The theme picked in Appearance"
                        trailing={<ThemeTrailing applied={applied === null} onEdit={null} name="" />}
                        onPress={() => applyTheme(null)}
                    />
                    {allThemes().map(entry => (
                        <TableRow
                            key={entry.id}
                            label={entry.theme.name}
                            subLabel={themeSummary(entry)}
                            icon={<Swatch theme={entry.theme} />}
                            trailing={
                                <ThemeTrailing applied={entry === applied} onEdit={() => open(entry)} name={entry.theme.name} />
                            }
                            onPress={() => applyTheme(entry.id)}
                        />
                    ))}
                </TableRowGroup>
                <TableRowGroup>
                    <TableRow
                        label="New theme"
                        icon={<TableRow.Icon IconComponent={PlusMediumIcon} />}
                        onPress={() => open(addTheme(newTheme()))}
                    />
                </TableRowGroup>
            </Stack>
        </ScrollView>
    );
}
