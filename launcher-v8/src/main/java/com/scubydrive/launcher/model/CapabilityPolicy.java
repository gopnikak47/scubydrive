package com.scubydrive.launcher.model;

/**
 * Pure Java capability & safety policy engine.
 * Enforces allowlisted public package launches and truthful unavailable states.
 */
public final class CapabilityPolicy {
    public static final String PKG_MAPS = "com.google.android.apps.maps";
    public static final String PKG_YOUTUBE_MUSIC = "com.google.android.apps.youtube.music";
    public static final String PKG_SPOTIFY = "com.spotify.music";
    public static final String PKG_ANDROID_AUTO = "com.google.android.projection.gearhead";

    public static final int MIN_PIP_SDK = 26;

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
                || PKG_ANDROID_AUTO.equals(pkg);
    }

    public static boolean isSystemPipSupported(int sdkInt, boolean hasSystemPipFeature) {
        return sdkInt >= MIN_PIP_SDK && hasSystemPipFeature;
    }

    public static String pipStatusLabel(int sdkInt, boolean hasSystemPipFeature) {
        if (isSystemPipSupported(sdkInt, hasSystemPipFeature)) {
            return "Hỗ trợ PiP hệ thống";
        }
        if (sdkInt < MIN_PIP_SDK) {
            return "Không khả dụng (cần Android 8+)";
        }
        return "Thiết bị không hỗ trợ PiP";
    }

    public static String bluetoothStatusShort(boolean hasBtFeature, boolean hasSettingsIntent) {
        if (!hasBtFeature) {
            return "Không khả dụng";
        }
        if (hasSettingsIntent) {
            return "Mở cài đặt";
        }
        return "Chưa xác minh";
    }

    public static String bluetoothStatusDetail(boolean hasBtFeature, boolean hasSettingsIntent) {
        if (!hasBtFeature) {
            return "Không phát hiện phần cứng Bluetooth công khai trên thiết bị này.";
        }
        if (hasSettingsIntent) {
            return "Mở cài đặt Bluetooth hệ thống để ghép nối. Trạng thái HFP rảnh tay chưa được xác minh.";
        }
        return "Không tìm thấy màn hình cài đặt Bluetooth công khai.";
    }

    public static String androidAutoStatus(boolean installed) {
        return installed ? "Đã cài đặt · Chưa xác minh" : "Chưa cài đặt";
    }

    public static String carPlayStatus() {
        return "Chưa hỗ trợ · Cần OEM";
    }

    public static final class TpmsSnapshot {
        public final boolean available;
        public final String statusLabel;
        public final String frontLeft;
        public final String frontRight;
        public final String rearLeft;
        public final String rearRight;

        public TpmsSnapshot(boolean available, String statusLabel,
                            String fl, String fr, String rl, String rr) {
            this.available = available;
            this.statusLabel = statusLabel;
            this.frontLeft = fl;
            this.frontRight = fr;
            this.rearLeft = rl;
            this.rearRight = rr;
        }
    }

    /** No public TPMS API is verified; never invent tire pressure values. */
    public static TpmsSnapshot resolveTpmsState() {
        return new TpmsSnapshot(false, "Chưa có dữ liệu", "—", "—", "—", "—");
    }
}
