// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { PlusMediumIcon } from "discord:design/components/Icon/native/redesign/generated/PlusMediumIcon.tsx";
import { showSimpleActionSheet, Stack, TableRadioGroup, TableRadioRow, TableRow, TableRowGroup } from "discord:design/native.tsx";
import { type Color, opaqueHex, withAlpha } from "./color";
import { ColorSample, pickColor } from "./screen-parts";
import { type BackgroundStyle, backgroundStyle, setBackgroundStyle, updateTheme } from "./store";
import { type Background, DEFAULT_BACKGROUND_MIX, MAX_BACKGROUND_COLORS, type ThemeEntry } from "./theme";
import { compiledColors } from "./tokens";

const BACKGROUND_ANGLES = [0, 45, 90, 135, 180, 225, 270, 315];

export function BackgroundSection({ entry }: { entry: ThemeEntry }) {
    const { theme } = entry;
    const { background } = theme;
    const setBackground = (next: Background | null) => updateTheme(entry.id, { ...theme, background: next });
    const withColors = (colors: Color[]) =>
        setBackground({ angle: background?.angle ?? 0, mix: background?.mix ?? DEFAULT_BACKGROUND_MIX, colors });
    const colors = background?.colors ?? [];
    const editColor = (index: number) =>
        showSimpleActionSheet({
            key: "ReseamThemeBackgroundColor",
            header: { title: `Background color ${index + 1}` },
            options: [
                {
                    label: "Pick a color",
                    onPress: () =>
                        pickColor(colors[index]!, color => withColors(colors.map((other, at) => (at === index ? color : other)))),
                },
                ...(colors.length > 1
                    ? [
                          {
                              label: "Remove color",
                              isDestructive: true,
                              onPress: () => withColors(colors.filter((_, at) => at !== index)),
                          },
                      ]
                    : []),
            ],
        });
    const addColor = () =>
        pickColor(colors.at(-1) ?? compiledColors(entry).BACKGROUND_BRAND!, color => withColors([...colors, withAlpha(color, 1)]), true);
    const presets: Record<number, string> = { 50: "Soft", [DEFAULT_BACKGROUND_MIX]: "Default", 100: "Vivid" };
    const strengths =
        background === null ? presets : { ...presets, [background.mix]: presets[background.mix] ?? `${background.mix}%` };
    const styleChoice =
        background === null ? null : (
            <TableRadioGroup
                title="Show background as"
                description="Applies on this phone; a shared file keeps the theme's background."
                value={backgroundStyle(entry.id)}
                onChange={(style: BackgroundStyle) => setBackgroundStyle(entry.id, style)}
                hasIcons={false}
            >
                <TableRadioRow key="gradient" value="gradient" label="Gradient" />
                <TableRadioRow key="solid" value="solid" label="Solid" subLabel="The first color only" />
                <TableRadioRow key="none" value="none" label="None" subLabel="The theme's colors without a background" />
            </TableRadioGroup>
        );
    if (entry.builtIn) return styleChoice;
    return (
        <Stack spacing={24}>
            {styleChoice}
            <TableRowGroup
                title="Background"
                description="Drawn behind the app like a Nitro theme, with see-through surfaces over it."
            >
                {colors.map((color, index) => (
                    <TableRow
                        key={index}
                        label={`Color ${index + 1}`}
                        subLabel={opaqueHex(color)}
                        trailing={<ColorSample color={color} />}
                        arrow
                        onPress={() => editColor(index)}
                    />
                ))}
                {colors.length < MAX_BACKGROUND_COLORS ? (
                    <TableRow label="Add color" icon={<TableRow.Icon IconComponent={PlusMediumIcon} />} onPress={addColor} />
                ) : null}
                {background === null ? null : (
                    <TableRow label="Remove background" variant="danger" onPress={() => setBackground(null)} />
                )}
            </TableRowGroup>
            {background === null ? null : (
                <TableRadioGroup
                    title="Direction"
                    value={background.angle}
                    onChange={(angle: number) => setBackground({ ...background, angle })}
                    hasIcons={false}
                >
                    {BACKGROUND_ANGLES.map(angle => (
                        <TableRadioRow key={angle} value={angle} label={`${angle}°`} />
                    ))}
                </TableRadioGroup>
            )}
            {background === null ? null : (
                <TableRadioGroup
                    title="Strength"
                    value={background.mix}
                    onChange={(mix: number) => setBackground({ ...background, mix })}
                    hasIcons={false}
                >
                    {Object.entries(strengths).map(([mix, label]) => (
                        <TableRadioRow key={mix} value={Number(mix)} label={label} />
                    ))}
                </TableRadioGroup>
            )}
        </Stack>
    );
}
