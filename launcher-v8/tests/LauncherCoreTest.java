package com.scubydrive.launcher;

import com.scubydrive.launcher.model.AutoProjection;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.model.TpmsReadings;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pure Java regression test suite for ScubyDrive V8 core models and safety policies. */
public final class LauncherCoreTest {
    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAIL: " + msg);
    }

    private static void assertEq(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("FAIL: " + msg + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    public static void main(String[] args) {
        assertEq("Chưa kết nối", CapabilityPolicy.connectedPhonesLabel(Collections.<String>emptyList()), "no phone");
        assertEq("Máy A", CapabilityPolicy.connectedPhonesLabel(Collections.singletonList("Máy A")), "one phone");
        assertEq("Máy A +1", CapabilityPolicy.connectedPhonesLabel(Arrays.asList("Máy A", "Máy B")), "two phones");
        assertEq(28, CapabilityPolicy.connectedPhonesLabel(Collections.singletonList(
                "Điện thoại có tên rất là dài dòng")).length(), "long name cut");

        // Opening a projection after the car starts
        AutoProjection car = AutoProjection.CARPLAY;
        AutoProjection auto = AutoProjection.ANDROID_AUTO;
        AutoProjection none = AutoProjection.OFF;
        assertEq(car, AutoProjection.parse(null), "CarPlay is the default");
        assertEq(none, AutoProjection.parse("OFF"), "saved choice");
        assertEq(car, car.choose(true, true, 0L), "CarPlay first when both phones are there");
        assertEq(auto, auto.choose(true, true, 0L), "Android Auto first when preferred");
        assertEq(none, car.choose(false, true, 9999L), "gives the iPhone time");
        assertEq(auto, car.choose(false, true, 10000L), "falls back to Android Auto");
        assertEq(car, auto.choose(true, false, 10000L), "falls back to CarPlay");
        assertEq(none, car.choose(false, false, 99999L), "no phone");
        assertEq(none, none.choose(true, true, 99999L), "switched off");

        // 0. Only DiPlay's own connection notification may be used to end CarPlay
        assertTrue(CapabilityPolicy.isCarPlaySession("com.shihab.diplay", "diplay_connection", 1), "DiPlay session");
        assertTrue(!CapabilityPolicy.isCarPlaySession("com.other.app", "diplay_connection", 1), "other app ignored");
        assertTrue(!CapabilityPolicy.isCarPlaySession("com.shihab.diplay", "updates", 1), "other channel ignored");
        assertTrue(!CapabilityPolicy.isCarPlaySession("com.shihab.diplay", null, 1), "missing channel ignored");
        assertTrue(!CapabilityPolicy.isCarPlaySession("com.shihab.diplay", "diplay_connection", 0), "no button");
        assertTrue(!CapabilityPolicy.isCarPlaySession("com.shihab.diplay", "diplay_connection", 2), "unknown buttons");

        // 1. State defaults, app reordering, CSV validation, reset
        LauncherState st = new LauncherState();
        assertEq(LauncherState.Screen.HOME, st.currentScreen, "default screen");
        assertEq(12, st.getAppOrder().size(), "default 12 app slots");
        assertTrue(st.moveApp(0, 2), "moveApp valid");
        assertEq("maps", st.getAppOrder().get(2), "maps moved to index 2");
        assertTrue(!st.moveApp(-1, 0), "moveApp rejects negative index");
        assertTrue(!st.moveApp(1, 1), "moveApp rejects no-op");
        st.setAppOrderCsv("settings,evil_pkg,maps,maps");
        List<String> sanitized = st.getAppOrder();
        assertEq("settings", sanitized.get(0), "valid first item");
        assertEq("maps", sanitized.get(1), "deduped valid second item");
        assertEq(12, sanitized.size(), "missing defaults restored, invalid dropped");
        st.setPreferredAudioId("com.unknown.video");
        assertEq("youtube_music", st.preferredAudioId, "rejects arbitrary audio id");
        st.setPreferredAudioId("spotify");
        assertEq("spotify", st.preferredAudioId, "accepts spotify audio id");
        st.resetAppearanceAndLayout();
        assertEq(LauncherState.ThemeMode.DARK, st.theme, "reset theme");
        assertEq("youtube_music", st.preferredAudioId, "reset audio");
        assertEq("maps", st.getAppOrder().get(0), "reset app order");

        // 2. Screen intent extra parsing & back hierarchy & dock tab
        assertEq(LauncherState.Screen.WALLPAPER_PICKER,
                LauncherState.parseScreenExtra("wallpaper-picker"), "parse hyphenated extra");
        assertEq(LauncherState.Screen.HOME,
                LauncherState.parseScreenExtra("unknown_route"), "unknown extra falls back to HOME");
        st.currentScreen = LauncherState.Screen.CONNECTION_HELP;
        assertEq(LauncherState.Screen.PHONE_CONNECTION, st.parentScreen(), "help parent");
        assertEq(1, st.dockTabIndex(), "help dock tab is Apps");
        st.currentScreen = LauncherState.Screen.WALLPAPER_PICKER;
        assertEq(LauncherState.Screen.SETTINGS, st.parentScreen(), "wallpaper parent");
        assertEq(2, st.dockTabIndex(), "wallpaper dock tab is Settings");
        st.currentScreen = LauncherState.Screen.HOME;
        assertEq(null, st.parentScreen(), "home has null parent");
        assertEq(0, st.dockTabIndex(), "home dock tab is 0");

        // 3. CapabilityPolicy strict allowlists & truthful unavailable states
        assertTrue(CapabilityPolicy.isAllowlistedPackage(CapabilityPolicy.PKG_MAPS), "maps allowed");
        assertTrue(CapabilityPolicy.isAllowlistedPackage(CapabilityPolicy.PKG_YOUTUBE_MUSIC), "yt music allowed");
        assertTrue(CapabilityPolicy.isAllowlistedPackage(CapabilityPolicy.PKG_SPOTIFY), "spotify allowed");
        assertTrue(CapabilityPolicy.isAllowlistedPackage(CapabilityPolicy.PKG_ANDROID_AUTO), "android auto allowed");
        assertTrue(CapabilityPolicy.isAllowlistedPackage("com.google.android.youtube"), "youtube allowed at the owner's request");
        assertTrue(!CapabilityPolicy.isAllowlistedPackage("com.example.oem.camera"), "oem camera rejected");
        assertTrue(!CapabilityPolicy.isSystemPipSupported(25, true), "PiP false below API 26");
        assertTrue(!CapabilityPolicy.isSystemPipSupported(29, false), "PiP false without feature");
        assertTrue(CapabilityPolicy.isSystemPipSupported(29, true), "PiP true API 29 + feature");
        assertEq("Không có Bluetooth", CapabilityPolicy.bluetoothStatusShort(false, false), "BT unavailable truthful");
        assertEq("Chạm để kết nối", CapabilityPolicy.bluetoothStatusShort(true, true), "BT never fabricates connected");
        assertTrue(CapabilityPolicy.isAllowlistedPackage("com.andrerinas.headunitrevived"), "open headunit allowed");
        assertTrue(CapabilityPolicy.isAllowlistedPackage("com.shihab.diplay"), "diplay allowed");
        assertTrue(!CapabilityPolicy.isAllowlistedPackage("com.shihab.diplay.example"), "diplay lookalike rejected");
        assertEq("Chưa cài đặt", CapabilityPolicy.projectionStatus(false), "missing projection app truthful");
        assertEq("Đã cài đặt", CapabilityPolicy.projectionStatus(true), "projection never claims connected");
        assertTrue(CapabilityPolicy.isAllowlistedPackage("com.syt.tmps"), "tpms app allowed");
        assertEq("Chạm để mở", CapabilityPolicy.tpmsStatusShort(true), "TPMS opens app, no readings claimed");
        assertEq("Chưa có dữ liệu", CapabilityPolicy.tpmsStatusShort(false), "TPMS missing truthful");
        assertTrue(CapabilityPolicy.isAllowlistedPackage("vn.vietmap.live"), "vietmap allowed");
        assertTrue(CapabilityPolicy.isAllowlistedPackage("com.vanced.android.youtube"), "youtube allowed");
        TpmsReadings readings = new TpmsReadings();
        CapabilityPolicy.TpmsSnapshot tpms = readings.snapshot(0L, true);
        assertTrue(!tpms.available, "TPMS truthfully unavailable");
        assertEq("—", tpms.frontLeft, "no fake FL pressure");
        assertEq("—", tpms.rearRight, "no fake RR pressure");
        assertEq("Chạm để mở", tpms.statusLabel, "no reading: offers the app");
        // Frames captured from the car, with the values the TPMS app showed for them.
        String log = " 1798626849.671  4655  4752 E TpmsDataSrcUsb: 0x00000000 ";
        assertTrue(readings.accept(log + "55 AA 08 00 42 5F 00 EA     U...B_..", 1000L), "FL frame");
        assertTrue(readings.accept(log + "55 AA 08 01 3B 4A 00 87", 1000L), "FR frame");
        assertTrue(readings.accept(log + "55 AA 08 10 41 52 00 F4", 1000L), "RL frame");
        assertTrue(readings.accept(log + "55 AA 08 11 52 59 00 ED", 9000L), "RR frame");
        assertTrue(!readings.accept(log + "55 AA 08 05 46 46 00 F2", 1000L), "spare ignored");
        assertTrue(!readings.accept(log + "55 AA 08 00 43 5F 00 EA", 1000L), "bad checksum rejected");
        assertTrue(!readings.accept(log + "55 AA 08 00 42", 1000L), "short frame rejected");
        assertTrue(!readings.accept(null, 1000L), "null line rejected");
        tpms = readings.snapshot(2000L, true);
        assertTrue(tpms.available && !tpms.hasAlert(), "live, no alert");
        assertEq("2,27", tpms.frontLeft, "FL matches TPMS app");
        assertEq("2,02", tpms.frontRight, "FR matches TPMS app");
        assertEq("2,23", tpms.rearLeft, "RL matches TPMS app");
        assertEq("2,82", tpms.rearRight, "RR matches TPMS app");
        assertEq("bar", tpms.statusLabel, "unit shown");
        tpms = readings.snapshot(17000L, true);
        assertEq("—", tpms.frontLeft, "stale value dropped");
        assertEq("2,82", tpms.rearRight, "fresh value kept");
        assertTrue(!readings.snapshot(60000L, true).available, "all stale: unavailable");
        readings.accept("55 AA 08 00 42 5F 08 E2", 70000L);
        readings.accept("55 AA 08 01 3B 4A 20 A7", 70000L);
        tpms = readings.snapshot(70000L, true);
        assertEq("Trước trái: xì hơi", tpms.statusLabel, "leak outranks lost signal");
        assertEq("—", tpms.frontRight, "no value without signal");
        assertTrue(tpms.hasAlert(), "alert flagged");

        // 4. ResponsiveMetrics & RAM tier wallpaper sampling
        ResponsiveMetrics m2000 = ResponsiveMetrics.compute(1333, 800, 48, "balanced", false);
        assertTrue(m2000.twoPane, "2000x1200@240dpi is two-pane");
        assertEq(4, m2000.appGridColumns, "2000x1200 uses 4 cols");
        assertTrue(m2000.minTouchTargetDp >= 56, "large screen comfortable touch target");
        assertEq(1280, m2000.wallpaperMaxPx, "balanced wallpaper cap");

        ResponsiveMetrics m1024 = ResponsiveMetrics.compute(1024, 600, 48, "lite", true);
        assertTrue(m1024.twoPane, "1024x600 is two-pane");
        assertEq(800, m1024.wallpaperMaxPx, "lite wallpaper cap");
        assertTrue(m1024.textScale > 1.0f, "large font increases textScale");

        ResponsiveMetrics mNarrow = ResponsiveMetrics.compute(480, 800, 40, "lite", false);
        assertTrue(!mNarrow.twoPane, "portrait is single-pane");
        assertEq(2, mNarrow.appGridColumns, "portrait uses 2 cols");
        assertTrue(mNarrow.minTouchTargetDp >= 48, "touch target never below 48dp");

        assertEq(2, ResponsiveMetrics.computeSampleSize(2560, 1536, 800), "sample size downsamples large wall");
        assertEq(1, ResponsiveMetrics.computeSampleSize(1280, 768, 1280), "sample size 1 when already bounded");

        System.out.println("LauncherCoreTest: all assertions passed!");
    }
}
