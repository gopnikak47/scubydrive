package com.scubydrive.launcher.model;

import java.util.List;

import java.util.Arrays;

/**
 * Pure Java capability & safety policy engine.
 * Enforces allowlisted public package launches and truthful unavailable states.
 */
public final class CapabilityPolicy {
    public static final String PKG_MAPS = "com.google.android.apps.maps";
    public static final String PKG_YOUTUBE_MUSIC = "com.google.android.apps.youtube.music";
    public static final String PKG_SPOTIFY = "com.spotify.music";
    public static final String PKG_ANDROID_AUTO = "com.google.android.projection.gearhead";
    /** Separate open-source receiver apps; ScubyDrive only opens them and bundles none of their code. */
    public static final String PKG_OPEN_HEADUNIT = "com.andrerinas.headunitrevived";
    public static final String PKG_DIPLAY = "com.shihab.diplay";
    public static final String OPEN_HEADUNIT_RECEIVER = "com.andrerinas.openheadunit.automation.AutomationReceiver";
    /** The head unit pauses phone music unless its own Bluetooth music screen was opened first. */
    public static final String PKG_CAR_APP = "com.ts.MainUI";
    public static final String PKG_CAR_CAMERA = "com.autochips.avmplayer";
    /** The screen that the unit's own menu opens; its settings and calibration screens are never opened. */
    public static final String CAR_CAMERA_SCREEN = "com.autochips.avmplayer.SurroundViewActivity";
    public static final String PREFS = "scubydrive_v8_prefs";
    public static final String CAR_BLUETOOTH_MUSIC = "com.ts.bt.BtMusicActivity";
    public static final String ACTION_OPEN_HEADUNIT_CONNECT = "com.andrerinas.openheadunit.ACTION_CONNECT";
    public static final String ACTION_OPEN_HEADUNIT_EXIT = "com.andrerinas.openheadunit.ACTION_EXIT";
    private static final String DIPLAY_SESSION_CHANNEL = "diplay_connection";
    /** USB receiver tire pressure app. It publishes no readings, so ScubyDrive opens it and shows none itself. */
    public static final String PKG_TPMS = "com.syt.tmps";
    public static final String TPMS_RECEIVER = "com.syt.tmps.BKReceiver";
    public static final String PKG_VIETMAP = "vn.vietmap.live";
    public static final String PKG_YOUTUBE_VANCED = "com.vanced.android.youtube";
    public static final String PKG_YOUTUBE = "com.google.android.youtube";

    public static final int MIN_PIP_SDK = 26;
    private static final int MAX_PHONE_NAME = 28;

    private CapabilityPolicy() {}

    public static String packageForSlot(String slotId) {
        if (slotId == null) return null;
        switch (slotId) {
            case "maps":
                return PKG_MAPS;
            case "youtube_music":
                return PKG_YOUTUBE_MUSIC;
            case "spotify":
                return PKG_SPOTIFY;
            case "android_auto":
                return PKG_ANDROID_AUTO;
            default:
                return null;
        }
    }

    public static boolean isAllowlistedPackage(String pkg) {
        return PKG_MAPS.equals(pkg)
                || PKG_YOUTUBE_MUSIC.equals(pkg)
                || PKG_SPOTIFY.equals(pkg)
                || PKG_ANDROID_AUTO.equals(pkg)
                || PKG_OPEN_HEADUNIT.equals(pkg)
                || PKG_DIPLAY.equals(pkg)
                || PKG_TPMS.equals(pkg)
                || PKG_VIETMAP.equals(pkg)
                || PKG_YOUTUBE_VANCED.equals(pkg)
                || PKG_YOUTUBE.equals(pkg);
    }

    public static boolean isSystemPipSupported(int sdkInt, boolean hasSystemPipFeature) {
        return sdkInt >= MIN_PIP_SDK && hasSystemPipFeature;
    }

    public static String pipStatusLabel(int sdkInt, boolean hasSystemPipFeature) {
        if (isSystemPipSupported(sdkInt, hasSystemPipFeature)) {
            return "Sẵn sàng";
        }
        if (sdkInt < MIN_PIP_SDK) {
            return "Máy này không có tính năng này";
        }
        return "Máy này không có tính năng này";
    }

    public static String bluetoothStatusShort(boolean hasBtFeature, boolean hasSettingsIntent) {
        if (!hasBtFeature) {
            return "Không có Bluetooth";
        }
        if (hasSettingsIntent) {
            return "Chạm để kết nối";
        }
        return "Chưa kết nối";
    }

    /** Names of phones connected right now; long names are cut so the header keeps its clock. */
    public static String connectedPhonesLabel(List<String> names) {
        if (names.isEmpty()) return "Chưa kết nối";
        String first = names.get(0);
        if (first.length() > MAX_PHONE_NAME) first = first.substring(0, MAX_PHONE_NAME - 1).trim() + "…";
        return names.size() == 1 ? first : first + " +" + (names.size() - 1);
    }

    /** ScubyDrive, CarPlay and Android Auto show calls themselves. */
    public static boolean hasOwnCallButtons(String pkg) {
        return "com.scubydrive.launcher".equals(pkg) || PKG_DIPLAY.equals(pkg) || PKG_OPEN_HEADUNIT.equals(pkg);
    }

    /** Owners see only "CarPlay" and "Android Auto", never the names of the receiver apps behind them. */
    public static String projectionStatus(boolean installed) {
        return installed ? "Đã cài đặt" : "Chưa cài đặt";
    }

    /** DiPlay's running session is its connection notification, whose only button disconnects. */
    public static boolean isCarPlaySession(String pkg, String channelId, int buttonCount) {
        return PKG_DIPLAY.equals(pkg) && DIPLAY_SESSION_CHANNEL.equals(channelId) && buttonCount == 1;
    }

    public static final class TpmsSnapshot {
        public final boolean available;
        public final String statusLabel;
        public final String frontLeft;
        public final String frontRight;
        public final String rearLeft;
        public final String rearRight;

        private final boolean[] alerts;

        /** Values and alerts are ordered front left, front right, rear left, rear right. */
        public TpmsSnapshot(boolean available, String statusLabel, String[] values, boolean[] alerts) {
            this.available = available;
            this.statusLabel = statusLabel;
            this.frontLeft = values[0];
            this.frontRight = values[1];
            this.rearLeft = values[2];
            this.rearRight = values[3];
            this.alerts = alerts.clone();
        }

        public boolean hasAlert() {
            return alerts[0] || alerts[1] || alerts[2] || alerts[3];
        }

        public boolean sameAs(TpmsSnapshot o) {
            return o != null && available == o.available && statusLabel.equals(o.statusLabel)
                    && frontLeft.equals(o.frontLeft) && frontRight.equals(o.frontRight)
                    && rearLeft.equals(o.rearLeft) && rearRight.equals(o.rearRight)
                    && Arrays.equals(alerts, o.alerts);
        }
    }

    public static String tpmsStatusShort(boolean appInstalled) {
        return appInstalled ? "Chạm để mở" : "Chưa có dữ liệu";
    }
}
