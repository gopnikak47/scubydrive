package com.scubydrive.launcher;

import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;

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
        // 1. State defaults, app reordering, CSV validation, reset
        LauncherState st = new LauncherState();
        assertEq(LauncherState.Screen.HOME, st.currentScreen, "default screen");
        assertEq(8, st.getAppOrder().size(), "default 8 app slots");
        assertTrue(st.moveApp(0, 2), "moveApp valid");
        assertEq("maps", st.getAppOrder().get(2), "maps moved to index 2");
        assertTrue(!st.moveApp(-1, 0), "moveApp rejects negative index");
        assertTrue(!st.moveApp(1, 1), "moveApp rejects no-op");
        st.setAppOrderCsv("settings,evil_pkg,maps,maps");
        List<String> sanitized = st.getAppOrder();
        assertEq("settings", sanitized.get(0), "valid first item");
        assertEq("maps", sanitized.get(1), "deduped valid second item");
        assertEq(8, sanitized.size(), "missing defaults restored, invalid dropped");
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
        assertTrue(!CapabilityPolicy.isAllowlistedPackage("com.google.android.youtube"), "full video youtube not allowlisted");
        assertTrue(!CapabilityPolicy.isAllowlistedPackage("com.example.oem.camera"), "oem camera rejected");
        assertTrue(!CapabilityPolicy.isSystemPipSupported(25, true), "PiP false below API 26");
        assertTrue(!CapabilityPolicy.isSystemPipSupported(29, false), "PiP false without feature");
        assertTrue(CapabilityPolicy.isSystemPipSupported(29, true), "PiP true API 29 + feature");
        assertEq("Không khả dụng", CapabilityPolicy.bluetoothStatusShort(false, false), "BT unavailable truthful");
        assertEq("Mở cài đặt", CapabilityPolicy.bluetoothStatusShort(true, true), "BT never fabricates connected");
        assertEq("Chưa cài đặt", CapabilityPolicy.androidAutoStatus(false), "AA uninstalled truthful");
        assertEq("Chưa hỗ trợ · Cần OEM", CapabilityPolicy.carPlayStatus(), "CarPlay truthful");
        CapabilityPolicy.TpmsSnapshot tpms = CapabilityPolicy.resolveTpmsState();
        assertTrue(!tpms.available, "TPMS truthfully unavailable");
        assertEq("—", tpms.frontLeft, "no fake FL pressure");
        assertEq("—", tpms.rearRight, "no fake RR pressure");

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
