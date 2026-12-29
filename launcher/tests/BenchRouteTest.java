package com.scubydrive.demo;

public final class BenchRouteTest {
    private static void expect(boolean expected, String url, boolean frame, boolean gesture, boolean entry, boolean active) {
        String result = BenchRoute.command(url, frame, gesture, entry, active);
        if ((result != null) != expected) throw new AssertionError("Unexpected route disposition");
    }
    public static void main(String[] args) {
        for (String token : new String[]{"enable","disable","maps","spotify","youtube-music","dialer","bluetooth",
                "theme-coast","theme-night","font-normal","font-large","preset-navigation","preset-media","preset-minimal","reset"}) {
            String url = BenchRoute.PREFIX + token;
            expect(true,url,true,true,true,true);
            expect(false,url,false,true,true,true);
            expect(false,url,true,false,true,true);
            expect(false,url,true,true,false,true);
            expect(false,url,true,true,true,false);
        }
        for (String forbidden : new String[]{"https://example.org","intent://maps","file:///android_asset/demo.js",
                "scubydrive://bench/maps?package=other","scubydrive://bench/%6daps","scubydrive://bench/maps#extra",
                "scubydrive://bench/diplay","scubydrive://bench/camera","scubydrive://bench/../maps",
                "scubydrive://bench/com.android.settings","scubydrive://bench/youtube"}) {
            expect(false,forbidden,true,true,true,true);
        }
        if (BenchRoute.packageFor("youtube") != null || BenchRoute.packageFor("diplay") != null ||
            BenchRoute.packageFor("camera") != null) throw new AssertionError("Unexpected app target");
        if (!"com.google.android.apps.youtube.music".equals(BenchRoute.packageFor("youtube-music")))
            throw new AssertionError("Wrong music target");
        System.out.println("PASS: exact native routes, explicit foreground main-frame gestures only, rejected arbitrary/OEM app targets.");
    }
}
