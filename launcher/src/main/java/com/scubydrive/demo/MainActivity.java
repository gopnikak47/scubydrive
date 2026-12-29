package com.scubydrive.demo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.ValueCallback;
import android.webkit.WebViewClient;
import android.widget.Toast;

/** Standalone bench preview. No vehicle API, background execution, permissions, or JS interface. */
public final class MainActivity extends Activity {
    private WebView web;
    private SharedPreferences preferences;
    private boolean readyReported, readinessRequested, pageLoaded, resumed, benchConfirmed;
    private static final String LOCAL = "file:///android_asset/";
    private static final String ENTRY = LOCAL + "bench.html";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences("appearance", MODE_PRIVATE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setNavigationBarColor(0xff0b1421);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(12,22,32));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings cfg = web.getSettings();
        cfg.setJavaScriptEnabled(true); // Bundled assets only. No JavaScript interface.
        cfg.setBlockNetworkLoads(true);
        cfg.setAllowContentAccess(false);
        cfg.setAllowFileAccess(false);
        cfg.setAllowFileAccessFromFileURLs(false);
        cfg.setAllowUniversalAccessFromFileURLs(false);
        cfg.setMediaPlaybackRequiresUserGesture(true);
        cfg.setBuiltInZoomControls(false);
        cfg.setSupportZoom(false);
        cfg.setDomStorageEnabled(false);
        cfg.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                if (view != web || !ENTRY.equals(url)) return;
                pageLoaded = true;
                pushState();
                maybeReportDrawn(view);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String url = req.getUrl().toString();
                String command = BenchRoute.command(url, req.isForMainFrame(), req.hasGesture(),
                        view == web && ENTRY.equals(view.getUrl()), resumed);
                if (command != null) {
                    handle(command);
                    return true;
                }
                // All non-entry navigations fail closed. No arbitrary file, HTTP, or Intent URLs.
                return !ENTRY.equals(url);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                // Legacy callback lacks a trustworthy main-frame/gesture indication.
                return !ENTRY.equals(url);
            }
        });
        setContentView(web);
        web.loadUrl(ENTRY);
    }

    private void maybeReportDrawn(WebView view) {
        if (readinessRequested || readyReported) return;
        readinessRequested = true;
        view.evaluateJavascript("window.scubyDriveReady === true", new ValueCallback<String>() {
          @Override public void onReceiveValue(String result) {
            if (view != web || isFinishing() || isDestroyed()) return;
            if (!"true".equals(result)) { readinessRequested = false; return; }
            view.postVisualStateCallback(1L, new WebView.VisualStateCallback() {
                @Override public void onComplete(long requestId) {
                    if (view != web || isFinishing() || isDestroyed()) return;
                    final ViewTreeObserver observer = view.getViewTreeObserver();
                    if (!observer.isAlive()) return;
                    observer.addOnDrawListener(new ViewTreeObserver.OnDrawListener() {
                        private boolean posted;
                        @Override public void onDraw() {
                            if (posted) return;
                            posted = true;
                            final ViewTreeObserver.OnDrawListener listener = this;
                            view.post(new Runnable() {
                                @Override public void run() {
                                    if (observer.isAlive()) observer.removeOnDrawListener(listener);
                                    if (view != web || readyReported || isFinishing() ||
                                            isDestroyed() || !view.isShown()) return;
                                    readyReported = true;
                                    reportFullyDrawn(); // App-only readiness; not AHU or camera boot.
                                }
                            });
                        }
                    });
                    view.invalidate();
                }
            });
          }
        });
    }

    private String theme() {
        return "night".equals(preferences.getString("theme", "coast")) ? "night" : "coast";
    }
    private String preset() {
        String p = preferences.getString("preset", "navigation");
        return ("media".equals(p) || "minimal".equals(p)) ? p : "navigation";
    }
    private boolean largeFont() { return preferences.getBoolean("large_font", false); }

    // Exact known packages only; never enumerate installed apps or collect identifiers.
    private Intent knownLaunchIntent(String command) {
        String pkg = BenchRoute.packageFor(command);
        if (pkg == null) return null;
        try {
            Intent intent = getPackageManager().getLaunchIntentForPackage(pkg);
            return intent != null && intent.getComponent() != null &&
                    pkg.equals(intent.getComponent().getPackageName()) ? intent : null;
        } catch (RuntimeException e) { return null; }
    }

    private boolean diplayPresent() {
        try {
            getPackageManager().getPackageInfo("com.shihab.diplay", 0);
            return true;
        } catch (android.content.pm.PackageManager.NameNotFoundException | SecurityException e) {
            return false;
        }
    }

    private void pushState() {
        if (web == null || !pageLoaded || !ENTRY.equals(web.getUrl())) return;
        // Only fixed, validated enum strings and booleans enter the bundled page.
        // Package presence is evaluated only after explicit isolated-bench consent.
        final boolean maps = benchConfirmed && knownLaunchIntent("maps") != null;
        final boolean spotify = benchConfirmed && knownLaunchIntent("spotify") != null;
        final boolean youtube = benchConfirmed && knownLaunchIntent("youtube-music") != null;
        final boolean diplay = benchConfirmed && diplayPresent();
        String js = "window.scubyNativeState && window.scubyNativeState(" +
                benchConfirmed + "," + maps + "," + spotify + "," + youtube + "," + diplay +
                ",'" + theme() + "','" + preset() + "'," + largeFont() + ")";
        web.evaluateJavascript(js, null);
    }

    private void handle(String command) {
        if ("enable".equals(command)) {
            if (benchConfirmed) return;
            new AlertDialog.Builder(this)
                    .setTitle("Bản thử nghiệm độc lập")
                    .setMessage("Chỉ xác nhận nếu đây là trình giả lập hoặc thiết bị Android thử nghiệm đã cô lập khỏi xe. Không dùng khi lái xe hoặc trên đầu Android đang kết nối với xe. Cho phép kiểm tra sự hiện diện của Google Maps, Spotify, YouTube Music và DiPlay trên thiết bị này. Không đọc dữ liệu ứng dụng.")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xác nhận thiết bị độc lập", new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int which) {
                            if (resumed && !isFinishing()) { benchConfirmed = true; pushState(); }
                        }
                    }).show();
            return;
        }
        if ("disable".equals(command)) { benchConfirmed = false; pushState(); return; }
        // App-local preferences are independent of device and OEM settings.
        SharedPreferences.Editor edit = preferences.edit();
        switch (command) {
            case "theme-coast": edit.putString("theme", "coast").apply(); pushState(); return;
            case "theme-night": edit.putString("theme", "night").apply(); pushState(); return;
            case "font-normal": edit.putBoolean("large_font", false).apply(); pushState(); return;
            case "font-large": edit.putBoolean("large_font", true).apply(); pushState(); return;
            case "preset-navigation": edit.putString("preset", "navigation").apply(); pushState(); return;
            case "preset-media": edit.putString("preset", "media").apply(); pushState(); return;
            case "preset-minimal": edit.putString("preset", "minimal").apply(); pushState(); return;
            case "reset": edit.clear().apply(); pushState(); return;
            default: break;
        }
        if (!benchConfirmed) { message("Chỉ mở ứng dụng thật sau khi xác nhận thiết bị thử độc lập."); return; }

        Intent intent;
        switch (command) {
            case "dialer": intent = new Intent(Intent.ACTION_DIAL); break;
            case "bluetooth": intent = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS); break;
            default: intent = knownLaunchIntent(command); break;
        }
        if (intent == null) { message("Ứng dụng chưa có hoặc không có màn hình mở được."); pushState(); return; }
        try {
            // User-initiated public entry point. No call, pairing, audio routing or device setting write.
            if (intent.resolveActivity(getPackageManager()) == null) {
                message("Thiết bị không có ứng dụng phù hợp."); return;
            }
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            message("Thiết bị không hỗ trợ mở ứng dụng này.");
            pushState();
        }
    }

    private void message(String text) { Toast.makeText(this, text, Toast.LENGTH_SHORT).show(); }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        pushState();
    }
    @Override protected void onPause() {
        resumed = false;
        super.onPause();
    }
    @Override public void onBackPressed() {
        if (web == null || !pageLoaded) { super.onBackPressed(); return; }
        final WebView current = web;
        current.evaluateJavascript("window.scubyBackHandled && window.scubyBackHandled()", new ValueCallback<String>() {
            @Override public void onReceiveValue(String value) {
                if (current == web && resumed && !"true".equals(value)) finishFromBack();
            }
        });
    }
    private void finishFromBack() { super.onBackPressed(); }
    @Override protected void onDestroy() {
        benchConfirmed = false;
        pageLoaded = false;
        if (web != null) { web.destroy(); web = null; }
        super.onDestroy();
    }
}
