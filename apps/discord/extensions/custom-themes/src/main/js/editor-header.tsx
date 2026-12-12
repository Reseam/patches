// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { useState } from "react";
import { CopyIcon } from "discord:design/components/Icon/native/redesign/generated/CopyIcon.tsx";
import { ShareIcon } from "discord:design/components/Icon/native/redesign/generated/ShareIcon.tsx";
import { TrashIcon } from "discord:design/components/Icon/native/redesign/generated/TrashIcon.tsx";
import {
    SearchBar,
    showSimpleActionSheet,
    Stack,
    TableRadioGroup,
    TableRadioRow,
    TableRow,
    TableRowGroup,
    TextInput,
} from "discord:design/native.tsx";
import { BackgroundSection } from "./background-section";
import { paletteAt, paletteFromSeed } from "./color";
import { BASE_NAMES, ColorSample, type Navigation, pickColor, THEME_EDITOR_ROUTE, useStyles } from "./screen-parts";
import { shareTheme } from "./share";
import { addTheme, deleteTheme, updateTheme, withoutKey } from "./store";
import { PALETTE_KEYS, type PaletteKey, type Theme, THEME_BASES, type ThemeBase, type ThemeEntry } from "./theme";
import { discordPaletteColor } from "./tokens";

const PALETTE_NAMES: Record<PaletteKey, string> = {
    neutral: "Neutral",
    brand: "Brand",
    red: "Red",
    green: "Green",
    yellow: "Yellow",
    blue: "Blue",
};
const PALETTE_SAMPLE_TONE = 50;

function NameField({ entry }: { entry: ThemeEntry }) {
    const [name, setName] = useState(entry.theme.name);
    const save = () => {
        const trimmed = name.trim();
        if (trimmed !== "" && trimmed !== entry.theme.name) updateTheme(entry.id, { ...entry.theme, name: trimmed });
    };
    return <TextInput label="Name" value={name} onChange={setName} onBlur={save} onSubmitEditing={save} returnKeyType="done" />;
}

export function EditorHeader({
    entry,
    navigation,
    search,
    setSearch,
}: {
    entry: ThemeEntry;
    navigation: Navigation;
    search: string;
    setSearch: (search: string) => void;
}) {
    const styles = useStyles();
    const { theme } = entry;
    const update = (changes: Partial<Theme>) => updateTheme(entry.id, { ...theme, ...changes });
    const choosePalette = (key: PaletteKey) => {
        const stops = theme.palettes[key];
        const pick = () =>
            pickColor(stops === undefined ? discordPaletteColor(key) : paletteAt(stops, PALETTE_SAMPLE_TONE, 1), seed =>
                update({ palettes: { ...theme.palettes, [key]: paletteFromSeed(seed) } }),
            );
        if (stops === undefined) return pick();
        showSimpleActionSheet({
            key: "ReseamThemePalette",
            header: { title: `${PALETTE_NAMES[key]} palette` },
            options: [
                { label: "Pick a color", onPress: pick },
                { label: "Use Discord's colors", onPress: () => update({ palettes: withoutKey(theme.palettes, key) }) },
            ],
        });
    };
    return (
        <Stack spacing={24} style={styles.search}>
            {entry.builtIn ? null : <NameField entry={entry} />}
            {entry.builtIn ? null : (
                <TableRadioGroup
                    title="Base theme"
                    value={theme.base}
                    onChange={(base: ThemeBase) => update({ base })}
                    hasIcons={false}
                >
                    {THEME_BASES.map(base => (
                        <TableRadioRow key={base} value={base} label={BASE_NAMES[base]} />
                    ))}
                </TableRadioGroup>
            )}
            {entry.builtIn ? null : (
                <TableRowGroup title="Palettes" description="A palette replaces one family of Discord's colors, tone for tone.">
                    {PALETTE_KEYS.map(key => {
                        const stops = theme.palettes[key];
                        return (
                            <TableRow
                                key={key}
                                label={PALETTE_NAMES[key]}
                                subLabel={stops === undefined ? "Discord's colors" : undefined}
                                trailing={
                                    stops === undefined ? null : <ColorSample color={paletteAt(stops, PALETTE_SAMPLE_TONE, 1)} />
                                }
                                arrow
                                onPress={() => choosePalette(key)}
                            />
                        );
                    })}
                </TableRowGroup>
            )}
            <BackgroundSection entry={entry} />
            <TableRowGroup>
                <TableRow label="Share" icon={<TableRow.Icon IconComponent={ShareIcon} />} onPress={() => shareTheme(theme)} />
                <TableRow
                    label="Duplicate"
                    icon={<TableRow.Icon IconComponent={CopyIcon} />}
                    onPress={() =>
                        navigation.replace(THEME_EDITOR_ROUTE, {
                            themeId: addTheme({ ...theme, name: `${theme.name} copy`, author: null }).id,
                        })
                    }
                />
                {entry.builtIn ? null : (
                    <TableRow
                        label="Delete"
                        variant="danger"
                        icon={<TableRow.Icon IconComponent={TrashIcon} variant="danger" />}
                        onPress={() =>
                            showSimpleActionSheet({
                                key: "ReseamThemeDelete",
                                header: { title: `Delete ${theme.name}?` },
                                options: [{ label: "Delete theme", isDestructive: true, onPress: () => deleteTheme(entry.id) }],
                            })
                        }
                    />
                )}
            </TableRowGroup>
            <TableRowGroup
                title="Colors"
                description={
                    entry.builtIn
                        ? "Duplicate the theme to change its colors."
                        : "Every color Discord draws with in this base theme."
                }
            />
            <SearchBar size="md" placeholder="Search colors" onChange={setSearch} defaultValue={search} />
        </Stack>
    );
}
