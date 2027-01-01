package com.scubydrive.launcher.ui;

import android.content.Context;

import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.AutoProjection;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.platform.DeviceCapabilities;
import com.scubydrive.launcher.platform.NowPlaying;

/** Shared immutable rendering context passed to each native V8 screen builder. */
public final class ScreenHost {
    public interface Actions {
        void navigate(LauncherState.Screen screen);
        void goBack();
        void persistAndRerender();
        void applyTheme(LauncherState.ThemeMode mode);
        void applyFont(LauncherState.FontPreset preset);
        void applyAutoProjection(AutoProjection choice);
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
        void launchCamera360();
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
    /** Null when no song details are available. */
    public final NowPlaying.Track track;

    public ScreenHost(Context context, LauncherState state, DeviceCapabilities caps,
                      ThemePalette pal, ResponsiveMetrics rm, Actions actions, long lastStartupMs,
                      CapabilityPolicy.TpmsSnapshot tpms, NowPlaying.Track track) {
        this.context = context;
        this.state = state;
        this.caps = caps;
        this.pal = pal;
        this.rm = rm;
        this.actions = actions;
        this.lastStartupMs = lastStartupMs;
        this.tpms = tpms;
        this.track = track;
    }

    public boolean isPlaying() {
        return track != null ? track.playing : caps.isMusicActive();
    }
}
