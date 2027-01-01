package com.scubydrive.launcher.model;

/** What ScubyDrive opens by itself, once, after the car starts. */
public enum AutoProjection {
    CARPLAY, ANDROID_AUTO, OFF;

    /** Phones reconnect one after another, so the preferred kind gets this long to show up. */
    public static final long PREFERRED_WAIT_MS = 10000L;

    /** Unknown or missing values mean the default. */
    public static AutoProjection parse(String name) {
        for (AutoProjection value : values()) if (value.name().equals(name)) return value;
        return CARPLAY;
    }

    /**
     * Returns OFF while there is nothing to open yet. The setting is a priority: when only the other kind of
     * phone is there after the wait, that one is opened.
     */
    public AutoProjection choose(boolean carPlayReady, boolean androidAutoReady, long waitedMs) {
        if (this == OFF) return OFF;
        if (this == CARPLAY ? carPlayReady : androidAutoReady) return this;
        if (waitedMs < PREFERRED_WAIT_MS) return OFF;
        return carPlayReady ? CARPLAY : androidAutoReady ? ANDROID_AUTO : OFF;
    }
}
