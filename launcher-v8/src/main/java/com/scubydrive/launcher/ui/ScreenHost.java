package com.scubydrive.launcher.ui;

import android.content.Context;

import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.platform.DeviceCapabilities;

/** Shared immutable rendering context passed to each native V8 screen builder. */
public final class ScreenHost {
    public interface Actions {
        void navigate(LauncherState.Screen screen);
        void goBack();
        void persistAndRerender();
        void applyTheme(LauncherState.ThemeMode mode);
        void applyFont(LauncherState.FontPreset preset);
        void applyPreset(LauncherState.HomePreset preset);
        void applyWallpaper(LauncherState.WallpaperId id);
        void resetAll();
        void requestPip();
        void launchMaps();
        void launchPreferredAudio();
        void launchSpotify();
        void launchYouTubeMusic();
        void launchLocalMusic();
        void launchAndroidAuto();
        void launchCarPlay();
        /** Opens the installed TPMS app, or the empty tire screen when there is none. */
        void openTpms();
        void launchVietmap();
        void launchYouTube();
        void launchStockLauncher();
        void launchDialer();
        void launchBluetoothSettings();
        void sendMediaKey(int keyCode);
    }

    public final Context context;
    public final LauncherState state;
    public final DeviceCapabilities caps;
    public final ThemePalette pal;
    public final ResponsiveMetrics rm;
    public final Actions actions;
    public final long lastStartupMs;
    public final CapabilityPolicy.TpmsSnapshot tpms;

    public ScreenHost(Context context, LauncherState state, DeviceCapabilities caps,
                      ThemePalette pal, ResponsiveMetrics rm, Actions actions, long lastStartupMs,
                      CapabilityPolicy.TpmsSnapshot tpms) {
        this.context = context;
        this.state = state;
        this.caps = caps;
        this.pal = pal;
        this.rm = rm;
        this.actions = actions;
        this.lastStartupMs = lastStartupMs;
        this.tpms = tpms;
    }
}
