package com.scubydrive.launcher.ui;

import com.scubydrive.launcher.model.LauncherState;

/** Material 3 automotive color palette derived directly from the ScubyDrive V6 visual reference. */
public final class ThemePalette {
    public final boolean dark;
    public final int bgBoot;
    public final int wallpaperScrimTop;
    public final int wallpaperScrimBottom;
    public final int primary;
    public final int onPrimary;
    public final int primaryContainer;
    public final int onPrimaryContainer;
    public final int cardSurface;
    public final int cardSurfaceSubtle;
    public final int cardElevated;
    public final int cardStroke;
    public final int cardStrokeActive;
    public final int dockBarBg;
    public final int dockInactiveBg;
    public final int pillNeutralBg;
    public final int pillNeutralStroke;
    public final int amberBg;
    public final int amberStroke;
    public final int amberText;
    public final int audioCircleBg;
    public final int audioIconTint;
    public final int phoneCircleBg;
    public final int phoneIconTint;
    public final int btCircleBg;
    public final int btIconTint;
    public final int carMatteBg;
    public final int textPrimary;
    public final int textSecondary;
    public final int textMuted;
    public final int rippleColor;

    private ThemePalette(boolean dark, int bgBoot, int scrimTop, int scrimBottom,
                         int primary, int onPrimary, int primaryContainer, int onPrimaryContainer,
                         int cardSurface, int cardSurfaceSubtle, int cardElevated,
                         int cardStroke, int cardStrokeActive,
                         int dockBarBg, int dockInactiveBg,
                         int pillNeutralBg, int pillNeutralStroke,
                         int amberBg, int amberStroke, int amberText,
                         int audioCircleBg, int audioIconTint,
                         int phoneCircleBg, int phoneIconTint,
                         int btCircleBg, int btIconTint,
                         int carMatteBg,
                         int textPrimary, int textSecondary, int textMuted,
                         int rippleColor) {
        this.dark = dark;
        this.bgBoot = bgBoot;
        this.wallpaperScrimTop = scrimTop;
        this.wallpaperScrimBottom = scrimBottom;
        this.primary = primary;
        this.onPrimary = onPrimary;
        this.primaryContainer = primaryContainer;
        this.onPrimaryContainer = onPrimaryContainer;
        this.cardSurface = cardSurface;
        this.cardSurfaceSubtle = cardSurfaceSubtle;
        this.cardElevated = cardElevated;
        this.cardStroke = cardStroke;
        this.cardStrokeActive = cardStrokeActive;
        this.dockBarBg = dockBarBg;
        this.dockInactiveBg = dockInactiveBg;
        this.pillNeutralBg = pillNeutralBg;
        this.pillNeutralStroke = pillNeutralStroke;
        this.amberBg = amberBg;
        this.amberStroke = amberStroke;
        this.amberText = amberText;
        this.audioCircleBg = audioCircleBg;
        this.audioIconTint = audioIconTint;
        this.phoneCircleBg = phoneCircleBg;
        this.phoneIconTint = phoneIconTint;
        this.btCircleBg = btCircleBg;
        this.btIconTint = btIconTint;
        this.carMatteBg = carMatteBg;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.textMuted = textMuted;
        this.rippleColor = rippleColor;
    }

    public static ThemePalette of(LauncherState.ThemeMode mode) {
        if (mode == LauncherState.ThemeMode.LIGHT) {
            return new ThemePalette(
                    false,
                    0xFFDCE6E8, 0x70EEF4F5, 0xA8E1E9E9,
                    0xFF1D6D5C, 0xFFFFFFFF, 0xFFD0EDE4, 0xFF0A332A,
                    0xEBF4F7F6, 0xDCE8EEEC, 0xF5FFFFFF,
                    0x260E1B18, 0xFF1D6D5C,
                    0xEBE7ECEB, 0xFFD8E2DF,
                    0xE3EBF1F0, 0x240F1C19,
                    0xFFF6E7CC, 0xFFD3AF75, 0xFF634214,
                    0xFFF2E0BE, 0xFF8C5B12,
                    0xFFD4ECE5, 0xFF155748,
                    0xFFD7E6EA, 0xFF1F5464,
                    0xFF3D4245,
                    0xFF101A18, 0xFF42524F, 0xFF667672,
                    0x261D6D5C
            );
        }
        return new ThemePalette(
                true,
                0xFF0E1B24, 0x3A0A141B, 0xB8090E0F,
                0xFF7DC8B4, 0xFF08241C, 0xFF1D463B, 0xFF9DE6D2,
                0xE61B201F, 0xED151918, 0xEB262C2B,
                0x1EFFFFFF, 0xFF7DC8B4,
                0xE3141818, 0xFF282D2C,
                0xD61A2326, 0x20FFFFFF,
                0xDE433320, 0xFF6B502D, 0xFFF2C98A,
                0xFF47351F, 0xFFF2C27A,
                0xFF204D41, 0xFFC7F3E6,
                0xFF243432, 0xFF8ED8C4,
                0xFF3D4245,
                0xFFF4F7F6, 0xFFC4CECC, 0xFF93A09D,
                0x337DC8B4
        );
    }
}
