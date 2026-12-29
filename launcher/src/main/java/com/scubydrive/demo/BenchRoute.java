package com.scubydrive.demo;

/** Exact, finite local navigation routes. Never parses arbitrary Intent URIs or package names. */
final class BenchRoute {
    static final String PREFIX = "scubydrive://bench/";
    static String command(String url, boolean mainFrame, boolean userGesture, boolean trustedEntry,
                          boolean foreground) {
        if (url == null || !mainFrame || !userGesture || !trustedEntry || !foreground ||
                !url.startsWith(PREFIX)) return null;
        String token = url.substring(PREFIX.length());
        switch (token) {
            case "enable": case "disable":
            case "maps": case "spotify": case "youtube-music": case "dialer": case "bluetooth":
            case "theme-coast": case "theme-night": case "font-normal": case "font-large":
            case "preset-navigation": case "preset-media": case "preset-minimal":
            case "reset":
                return token;
            default: return null;
        }
    }

    static String packageFor(String command) {
        switch (command) {
            case "maps": return "com.google.android.apps.maps";
            case "spotify": return "com.spotify.music";
            case "youtube-music": return "com.google.android.apps.youtube.music";
            default: return null;
        }
    }
}
