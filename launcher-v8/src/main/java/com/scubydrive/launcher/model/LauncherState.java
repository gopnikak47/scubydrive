package com.scubydrive.launcher.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pure Java launcher navigation and preference state (no Android imports, unit-testable). */
public final class LauncherState {
    public enum Screen {
        HOME,
        APPS,
        SETTINGS,
        NAVIGATION,
        AUDIO_PLAYER,
        AUDIO_SOURCES,
        PHONE,
        BLUETOOTH,
        PHONE_CONNECTION,
        CONNECTION_HELP,
        TPMS,
        WALLPAPER_PICKER,
        HOME_EDITOR,
        APP_ORDER_EDITOR
    }

    public enum ThemeMode {
        DARK,
        LIGHT
    }

    public enum FontPreset {
        NORMAL,
        LARGE
    }

    public enum HomePreset {
        NAVIGATION,
        MEDIA,
        MINIMAL
    }

    public enum WallpaperId {
        COAST,
        MOUNTAIN,
        ABSTRACT
    }

    public static final List<String> DEFAULT_APP_ORDER = Collections.unmodifiableList(Arrays.asList(
            "maps",
            "vietmap",
            "youtube_music",
            "youtube",
            "phone",
            "bluetooth",
            "android_auto",
            "apple_carplay",
            "tpms",
            "camera_360",
            "settings",
            "stock_launcher"
    ));

    public static final List<String> AUDIO_SOURCE_IDS = Collections.unmodifiableList(Arrays.asList(
            "youtube_music",
            "spotify",
            "local_audio"
    ));

    public Screen currentScreen = Screen.HOME;
    public ThemeMode theme = ThemeMode.DARK;
    public FontPreset fontPreset = FontPreset.NORMAL;
    public HomePreset homePreset = HomePreset.NAVIGATION;
    public WallpaperId wallpaperId = WallpaperId.COAST;
    public boolean showStatusStrip = true;
    public boolean showTpmsCard = true;
    public boolean showProjectionCard = true;
    public String preferredAudioId = "youtube_music";
    public AutoProjection autoProjection = AutoProjection.CARPLAY;
    private final List<String> appOrder = new ArrayList<String>(DEFAULT_APP_ORDER);

    public List<String> getAppOrder() {
        return Collections.unmodifiableList(appOrder);
    }

    public void setAppOrderCsv(String csv) {
        appOrder.clear();
        if (csv != null && csv.trim().length() > 0) {
            String[] parts = csv.split(",");
            for (String raw : parts) {
                String id = raw.trim();
                if (DEFAULT_APP_ORDER.contains(id) && !appOrder.contains(id)) {
                    appOrder.add(id);
                }
            }
        }
        for (String id : DEFAULT_APP_ORDER) {
            if (!appOrder.contains(id)) {
                appOrder.add(id);
            }
        }
    }

    public String getAppOrderCsv() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < appOrder.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(appOrder.get(i));
        }
        return sb.toString();
    }

    public boolean moveApp(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= appOrder.size()
                || toIndex < 0 || toIndex >= appOrder.size()
                || fromIndex == toIndex) {
            return false;
        }
        String item = appOrder.remove(fromIndex);
        appOrder.add(toIndex, item);
        return true;
    }

    public void setPreferredAudioId(String id) {
        if (id != null && AUDIO_SOURCE_IDS.contains(id)) {
            this.preferredAudioId = id;
        }
    }

    public void resetAppearanceAndLayout() {
        theme = ThemeMode.DARK;
        fontPreset = FontPreset.NORMAL;
        homePreset = HomePreset.NAVIGATION;
        wallpaperId = WallpaperId.COAST;
        showStatusStrip = true;
        showTpmsCard = true;
        showProjectionCard = true;
        preferredAudioId = "youtube_music";
        appOrder.clear();
        appOrder.addAll(DEFAULT_APP_ORDER);
    }

    public static Screen parseScreenExtra(String raw) {
        if (raw == null || raw.trim().length() == 0) {
            return Screen.HOME;
        }
        String norm = raw.trim().toUpperCase().replace('-', '_');
        for (Screen s : Screen.values()) {
            if (s.name().equals(norm)) {
                return s;
            }
        }
        return Screen.HOME;
    }

    public Screen parentScreen() {
        switch (currentScreen) {
            case NAVIGATION:
            case AUDIO_PLAYER:
            case PHONE:
            case TPMS:
                return Screen.HOME;
            case AUDIO_SOURCES:
                return Screen.AUDIO_PLAYER;
            case BLUETOOTH:
            case PHONE_CONNECTION:
                return Screen.HOME;
            case CONNECTION_HELP:
                return Screen.PHONE_CONNECTION;
            case WALLPAPER_PICKER:
            case HOME_EDITOR:
            case APP_ORDER_EDITOR:
                return Screen.SETTINGS;
            case APPS:
            case SETTINGS:
                return Screen.HOME;
            case HOME:
            default:
                return null;
        }
    }

    public int dockTabIndex() {
        switch (currentScreen) {
            case HOME:
                return 0;
            case SETTINGS:
            case WALLPAPER_PICKER:
            case HOME_EDITOR:
            case APP_ORDER_EDITOR:
                return 2;
            case APPS:
            case NAVIGATION:
            case AUDIO_PLAYER:
            case AUDIO_SOURCES:
            case PHONE:
            case BLUETOOTH:
            case PHONE_CONNECTION:
            case CONNECTION_HELP:
            case TPMS:
            default:
                return 1;
        }
    }
}
