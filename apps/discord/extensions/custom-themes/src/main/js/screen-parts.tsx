// SPDX-FileCopyrightText: 2026 Reseam contributors <https://reseam.app>
// SPDX-License-Identifier: AGPL-3.0-or-later

import { View } from "react-native";
import Tokens from "discord:../discord_common/js/packages/tokens/native.tsx";
import { createStyles } from "discord:design/native.tsx";
import showColorPicker from "discord:modules/color_picker/native/showCustomColorPickerActionSheet.tsx";
import { type Color, formatColor, fromRgbInt, rgbInt } from "./color";
import type { ThemeBase } from "./theme";

export const THEMES_ROUTE = "RESEAM_THEMES";
export const THEME_EDITOR_ROUTE = "RESEAM_THEME_EDITOR";

export const BASE_NAMES: Record<ThemeBase, string> = { darker: "Dark", midnight: "Midnight", light: "Light" };

export interface Navigation {
    navigate(route: string, params: { themeId: string }): void;
    replace(route: string, params: { themeId: string }): void;
    goBack(): void;
}

let styles: (() => Record<"screen" | "swatch" | "swatchHalf" | "colorSample" | "search" | "trailing", object>) | null =
    null;

export const useStyles = () =>
    (styles ??= createStyles({
        screen: { padding: Tokens.space.PX_16, paddingBottom: Tokens.space.PX_24 },
        swatch: {
            width: 32,
            height: 32,
            borderRadius: 16,
            overflow: "hidden",
            flexDirection: "row",
            borderWidth: 1,
            borderColor: Tokens.colors.BORDER_SUBTLE,
        },
        swatchHalf: { flex: 1 },
        colorSample: { width: 28, height: 28, borderRadius: 8, borderWidth: 1, borderColor: Tokens.colors.BORDER_SUBTLE },
        search: { marginBottom: Tokens.space.PX_8 },
        trailing: { flexDirection: "row", alignItems: "center", gap: Tokens.space.PX_12 },
    }))();

// Discord's picker reports the color on Select and again as it closes.
export function pickColor(color: Color, onPick: (color: Color) => void, adding = false) {
    let last = adding ? null : rgbInt(color);
    showColorPicker({
        color: rgbInt(color),
        onSelect: (value: number) => {
            if (value === last) return;
            last = value;
            onPick(fromRgbInt(value, color.a));
        },
    });
}

export function ColorSample({ color }: { color: Color }) {
    const styles = useStyles();
    return <View style={[styles.colorSample, { backgroundColor: formatColor(color) }]} />;
}
