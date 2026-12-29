package com.scubydrive.demo;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;

/** Offline interactive design preview only. No Android, vehicle, or OEM service integration. */
public final class MainActivity extends Activity {
    private WebView web;
    private static final String LOCAL = "file:///android_asset/";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setNavigationBarColor(0xff0b1421);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(12,22,32));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings cfg = web.getSettings();
        cfg.setJavaScriptEnabled(true); // App's own bundled script only; no JS bridge.
        cfg.setBlockNetworkLoads(true);
        cfg.setAllowContentAccess(false);
        cfg.setAllowFileAccess(false); // Android asset URLs remain available.
        cfg.setAllowFileAccessFromFileURLs(false);
        cfg.setAllowUniversalAccessFromFileURLs(false);
        cfg.setMediaPlaybackRequiresUserGesture(true);
        cfg.setBuiltInZoomControls(false);
        cfg.setSupportZoom(false);
        cfg.setDomStorageEnabled(false);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return !req.getUrl().toString().startsWith(LOCAL);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !url.startsWith(LOCAL);
            }
        });
        setContentView(web);
        web.loadUrl(LOCAL + "index.html");
    }
    @Override public void onBackPressed() {
        if (web != null) web.evaluateJavascript("window.demoBack && window.demoBack()", null);
        else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }
}
