package com.scubydrive.demo;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.graphics.Color;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;

/** Offline interactive design preview only. No Android, vehicle, or OEM service integration. */
public final class MainActivity extends Activity {
    private WebView web;
    private boolean readyReported;
    private boolean readinessRequested;
    private static final String LOCAL = "file:///android_asset/";
    private static final String ENTRY = LOCAL + "index.html";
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
            @Override public void onPageFinished(WebView view, String url) {
                if (view != web || !ENTRY.equals(url) || readinessRequested || readyReported) return;
                readinessRequested = true;
                // The local UI signals after rendering Home and registering click handlers.
                // No injected JS bridge, device data, or external page is involved.
                view.evaluateJavascript("window.scubyDriveReady === true", result -> {
                    if (web != view || isFinishing() || isDestroyed()) return;
                    if (!"true".equals(result)) {
                        readinessRequested = false;
                        return; // A broken/unfinished UI must not be counted as ready.
                    }
                    view.postVisualStateCallback(1L, new WebView.VisualStateCallback() {
                        @Override public void onComplete(long requestId) {
                            if (web != view || isFinishing() || isDestroyed()) return;
                            final ViewTreeObserver observer = view.getViewTreeObserver();
                            if (!observer.isAlive()) return;
                            observer.addOnDrawListener(new ViewTreeObserver.OnDrawListener() {
                                private boolean posted;
                                @Override public void onDraw() {
                                    if (posted) return;
                                    posted = true;
                                    // Remove and report after the actual drawing traversal.
                                    view.post(() -> {
                                        if (observer.isAlive()) observer.removeOnDrawListener(this);
                                        if (web != view || readyReported || isFinishing() ||
                                                isDestroyed() || !view.isShown()) return;
                                        readyReported = true;
                                        // App readiness only, NOT physical AHU boot.
                                        reportFullyDrawn();
                                    });
                                }
                            });
                            view.invalidate();
                        }
                    });
                });
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return !req.getUrl().toString().startsWith(LOCAL);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !url.startsWith(LOCAL);
            }
        });
        setContentView(web);
        web.loadUrl(ENTRY);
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

