import { get, writable, derived, type Writable, type Readable } from 'svelte/store';
import { getModuleSettings } from '../integration/rest';
import {listenAlways} from '../integration/ws';
import type {ConfigurableSetting, TextSetting} from '../integration/types';
import type {HudValueChangeEvent} from "../integration/events";
import { type ColorFormats, convertColor4b, type ThemeColors} from "../util/color_utils";

export const themeColors: Writable<ThemeColors> = writable({
    primary: convertColor4b(0x4677ff),
    secondary: convertColor4b(0xc7b9ff),
    shadowColor: convertColor4b(0x000000)
});

export const primaryColor: Readable<ColorFormats> = derived(
    themeColors,
    ($tc) => $tc.primary
);

export const secondaryColor: Readable<ColorFormats> = derived(
    themeColors,
    ($tc) => $tc.secondary
);

export const shadowColor: Readable<ColorFormats> = derived(
    themeColors,
    ($tc) => $tc.shadowColor
);

export const clientName = writable<string>("");
export const scoreboardIP = writable<string>("");
export const shadow = writable<boolean>(false);
export const hudScaleFactor: Writable<number> = writable(1);
export const shadowStrength: Writable<number> = writable(16);
export const borderRadius: Writable<number> = writable(6);

export const primaryHex: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.primary.hex
);

export const secondaryHex: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.secondary.hex
);

export const shadowHex: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.shadowColor.hex
);

export const primaryRgb: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.primary.rgb
);

export const secondaryRgb: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.secondary.rgb
);

export const shadowRgb: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.shadowColor.rgb
);

export const primaryHsl: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.primary.hsl
);

export const secondaryHsl: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.secondary.hsl
);

export const shadowHsl: Readable<string> = derived(
    themeColors,
    ($tc) => $tc.shadowColor.hsl
);

function applyThemeColors(colors: ThemeColors): void {
    themeColors.set(colors);
    updateCssVariables(colors, get(shadowStrength), get(borderRadius));
}

export function updateThemeColors(colors: Record<string, number>): void {
    const primary = colors.primary;
    const secondary = colors.secondary;
    const tint = colors.tint;

    if (primary === undefined || secondary === undefined || tint === undefined) {
        return;
    }

    applyThemeColors({
        primary: convertColor4b(primary),
        secondary: convertColor4b(secondary),
        shadowColor: convertColor4b(tint)
    });
}

export function updateThemeColor(name: string, value: number): void {
    const current = get(themeColors);

    switch (name.toLowerCase()) {
        case 'primary':
            applyThemeColors({ ...current, primary: convertColor4b(value) });
            break;
        case 'secondary':
            applyThemeColors({ ...current, secondary: convertColor4b(value) });
            break;
        case 'tint':
            applyThemeColors({ ...current, shadowColor: convertColor4b(value) });
            break;
    }
}

function updateCssVariables(colors: ThemeColors, shadowStrengthValue: number, borderRadiusValue: number): void {
    if (typeof document === 'undefined') return;

    const primaryRgbValues = colors.primary.rgb;
    const secondaryRgbValues = colors.secondary.rgb;
    const shadowRgbValues = colors.shadowColor.rgb;

    const shadowY = shadowStrengthValue / 4;
    const insetBlur = (shadowY + shadowStrengthValue) / 2;

    document.documentElement.style.setProperty('--primary-color', colors.primary.hex);
    document.documentElement.style.setProperty('--secondary-color', colors.secondary.hex);
    document.documentElement.style.setProperty('--shadow-color', colors.shadowColor.hex);
    document.documentElement.style.setProperty('--primary-color-rgb', primaryRgbValues);
    document.documentElement.style.setProperty('--secondary-color-rgb', secondaryRgbValues);
    document.documentElement.style.setProperty('--shadow-color-rgb', shadowRgbValues);
    document.documentElement.style.setProperty('--primary-color-hsl', colors.primary.hsl);
    document.documentElement.style.setProperty('--secondary-color-hsl', colors.secondary.hsl);
    document.documentElement.style.setProperty('--shadow-color-hsl', colors.shadowColor.hsl);
    document.documentElement.style.setProperty('--border-radius', `${borderRadiusValue}px`);
    document.documentElement.style.setProperty(
        '--box-shadow',
        `0 ${shadowY}px ${shadowStrengthValue}px color-mix(in srgb, rgb(${shadowRgbValues}) 60%, transparent), inset 0 0 ${insetBlur}px rgba(255, 255, 255, 0.05)`
    );
}

async function loadInitialSettings(): Promise<void> {
    try {
        const settings = await getModuleSettings('HUD');
        updateHudSettings(settings);
    } catch (error) {
        console.error('Failed to load HUD settings:', error);
    }
}

function updateHudSettings(settings: ConfigurableSetting): void {
    const customization = settings.value.find(v => v.name === "Customization") as ConfigurableSetting;

    const shadowStrengthSetting = customization.value.find(v => v.name === "ShadowStrength")?.value as number;
    shadowStrength.set(shadowStrengthSetting ?? 16);

    const scaleFactor = customization.value.find(v => v.name === "ScaleFactor")?.value as number ?? 1;
    hudScaleFactor.set(scaleFactor);

    const clientNameSetting = customization.value.find(v => v.name === "ClientName") as TextSetting;
    clientName.set(clientNameSetting?.value ?? "");

    const scoreboardIPSetting = customization.value.find(v => v.name === "ScoreboardIP") as TextSetting;
    scoreboardIP.set(scoreboardIPSetting?.value ?? "");

    const borderRadiusSetting = customization.value.find(v => v.name === "BorderRadius")?.value as number;
    borderRadius.set(borderRadiusSetting ?? 6);

    updateCssVariables(get(themeColors), shadowStrengthSetting ?? 16, borderRadiusSetting ?? 6);
}

listenAlways("hudValueChange", (e: HudValueChangeEvent) => {
    updateHudSettings(e.configurable);
});

loadInitialSettings().catch(console.error);
