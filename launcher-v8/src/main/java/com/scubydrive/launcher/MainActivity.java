package com.scubydrive.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PictureInPictureParams;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.Rational;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.scubydrive.launcher.config.PlanConfig;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.model.TpmsReadings;
import com.scubydrive.launcher.platform.BluetoothPhones;
import com.scubydrive.launcher.platform.DeviceCapabilities;
import com.scubydrive.launcher.platform.ProjectionSwitch;
import com.scubydrive.launcher.platform.TpmsLogReader;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;
import com.scubydrive.launcher.ui.WallpaperLoader;
import com.scubydrive.launcher.ui.screens.AppsScreen;
import com.scubydrive.launcher.ui.screens.AudioScreen;
import com.scubydrive.launcher.ui.screens.HomeScreen;
import com.scubydrive.launcher.ui.screens.NavigationScreen;
import com.scubydrive.launcher.ui.screens.PhoneConnectScreen;
import com.scubydrive.launcher.ui.screens.SettingsScreen;
import com.scubydrive.launcher.ui.screens.TpmsScreen;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * ScubyDrive V8 Native Automotive Launcher (standalone bench preview).
 * Pure native Android Views: zero WebView, zero vehicle/CAN/OEM camera access. READ_LOGS and notification access
 * (ProjectionSwitch) stay off until the owner grants them over adb.
 */
public final class MainActivity extends Activity implements ScreenHost.Actions {
    private static final String TAG = "ScubyDriveStartup";
    private static final String PREFS = "scubydrive_v8_prefs";
    private static final String STATE_SCREEN = "current_screen";
    private static final long TPMS_CHECK_MS = 5000L;
    /** Time for the projection app being closed to release Wi-Fi Direct. */
    private static final long PROJECTION_RELEASE_MS = 1500L;
    /** Bluetooth reports a phone slightly before its state can be read back. */
    private static final long PHONE_SETTLE_MS = 700L;

    private final LauncherState state = new LauncherState();
    private final WallpaperLoader wallpaperLoader = new WallpaperLoader();
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private DeviceCapabilities caps;
    private SharedPreferences prefs;

    private FrameLayout rootFrame;
    private ImageView wallpaperView;
    private View scrimView;
    private LinearLayout shellColumn;
    private FrameLayout contentSlot;
    private TextView headerClockView;
    private TextView headerSubtitleView;
    private boolean inPipMode = false;
    private boolean resumed = false;
    private boolean firstResume = true;
    private boolean renderedMusicActive = false;
    private LauncherState.Screen renderedScreen = null;
    private long createStartMs = 0L;
    private long lastStartupMs = 0L;
    private boolean startupReported = false;
    private int insetLeft = 0, insetTop = 0, insetRight = 0, insetBottom = 0;

    /** System push (API 26+): keeps play/pause truthful without polling. */
    private final AudioManager.AudioPlaybackCallback playbackCallback = new AudioManager.AudioPlaybackCallback() {
        @Override
        public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
            refreshMusicState();
        }
    };

    private final TpmsReadings tpmsReadings = new TpmsReadings();
    private TpmsLogReader tpmsReader;
    private CapabilityPolicy.TpmsSnapshot shownTpms;

    /** Drops values that stopped arriving and restarts the reader if logcat ended. */
    private final Runnable tpmsCheck = new Runnable() {
        @Override
        public void run() {
            tpmsReader.start();
            refreshTpms();
            clockHandler.postDelayed(this, TPMS_CHECK_MS);
        }
    };

    private final Runnable openCarPlay = new Runnable() {
        @Override
        public void run() {
            caps.launchAllowlistedPackage(CapabilityPolicy.PKG_DIPLAY);
        }
    };

    /** Phone picked for Android Auto; null lets Open Headunit use the last one. */
    private String androidAutoPhone;
    private AlertDialog phoneChooser;

    private final Runnable openAndroidAuto = new Runnable() {
        @Override
        public void run() {
            caps.launchAllowlistedPackage(CapabilityPolicy.PKG_OPEN_HEADUNIT);
            if (androidAutoPhone != null) {
                ProjectionSwitch.connectAndroidAuto(MainActivity.this, androidAutoPhone);
            }
        }
    };

    private final Runnable phoneCheck = new Runnable() {
        @Override
        public void run() {
            if (caps.refreshPhones() && resumed && !inPipMode) renderCurrentState();
        }
    };

    private final BroadcastReceiver phoneReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            clockHandler.removeCallbacks(phoneCheck);
            clockHandler.postDelayed(phoneCheck, PHONE_SETTLE_MS);
        }
    };

    private final Runnable musicCheck = new Runnable() {
        @Override
        public void run() {
            refreshMusicState();
        }
    };

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateClockViews();
            scheduleNextMinuteTick();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        createStartMs = SystemClock.elapsedRealtime();
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        caps = new DeviceCapabilities(this);
        tpmsReader = new TpmsLogReader(this, clockHandler, new TpmsLogReader.Listener() {
            @Override public void onTpmsLine(String line) {
                if (tpmsReadings.accept(line, SystemClock.elapsedRealtime())) refreshTpms();
            }
        });
        UiFactory.initFonts(this);
        loadPrefs();
        if (savedInstanceState != null) {
            // Recreated by the system: keep the user's screen instead of replaying the launch intent.
            state.currentScreen = LauncherState.parseScreenExtra(savedInstanceState.getString(STATE_SCREEN));
        } else {
            applyScreenIntent(getIntent());
        }

        setupRootShell();
        renderCurrentState();
        reportReadyOnce();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        applyScreenIntent(intent);
        renderCurrentState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        updateClockViews();
        scheduleNextMinuteTick();
        caps.watchPlayback(playbackCallback, clockHandler);
        IntentFilter phoneEvents = new IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED);
        phoneEvents.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        phoneEvents.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        registerReceiver(phoneReceiver, phoneEvents);
        clockHandler.removeCallbacks(tpmsCheck);
        if (caps.tpmsAppInstalled && tpmsReader.isPermitted()) clockHandler.post(tpmsCheck);
        if (firstResume) {
            // onCreate has just probed capabilities and rendered; do not build the UI twice.
            firstResume = false;
            return;
        }
        boolean capsChanged = caps.refresh();
        if (!inPipMode && (capsChanged || renderedMusicActive != caps.isMusicActive())) {
            renderCurrentState();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SCREEN, state.currentScreen.name());
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (inPipMode) {
            updateClockViews();
            scheduleNextMinuteTick();
        }
    }

    @Override
    protected void onStop() {
        clockHandler.removeCallbacks(clockTick);
        super.onStop();
    }

    @Override
    protected void onPause() {
        cancelPendingProjection();
        resumed = false;
        caps.unwatchPlayback(playbackCallback);
        unregisterReceiver(phoneReceiver);
        clockHandler.removeCallbacks(phoneCheck);
        clockHandler.removeCallbacks(tpmsCheck);
        tpmsReader.stop();
        clockHandler.removeCallbacks(musicCheck);
        clockHandler.removeCallbacks(clockTick);
        super.onPause();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (!inPipMode) {
            renderCurrentState();
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        inPipMode = isInPictureInPictureMode;
        renderCurrentState();
        // A PiP window is visible but paused, so its clock must keep ticking until onStop.
        scheduleNextMinuteTick();
    }

    @Override
    public void onBackPressed() {
        LauncherState.Screen parent = state.parentScreen();
        if (parent != null) {
            navigate(parent);
        } else if (!caps.isDefaultHome()) {
            super.onBackPressed();
        }
    }

    private void setupRootShell() {
        rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(ThemePalette.of(state.theme).bgBoot);

        wallpaperView = new ImageView(this);
        wallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        rootFrame.addView(wallpaperView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        scrimView = new View(this);
        rootFrame.addView(scrimView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        shellColumn = new LinearLayout(this);
        shellColumn.setOrientation(LinearLayout.VERTICAL);
        rootFrame.addView(shellColumn, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        rootFrame.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int l = insets.getSystemWindowInsetLeft();
                int t = insets.getSystemWindowInsetTop();
                int r = insets.getSystemWindowInsetRight();
                int b = insets.getSystemWindowInsetBottom();
                if (l != insetLeft || t != insetTop || r != insetRight || b != insetBottom) {
                    insetLeft = l;
                    insetTop = t;
                    insetRight = r;
                    insetBottom = b;
                    applyShellPadding();
                }
                return insets;
            }
        });

        setContentView(rootFrame);
    }

    private void applyShellPadding() {
        if (shellColumn == null) return;
        ResponsiveMetrics rm = currentMetrics();
        int padH = UiFactory.dp(this, rm.outerPaddingDp);
        int padTop = UiFactory.dp(this, rm.compactHeight ? 4 : 6);
        int padBottom = UiFactory.dp(this, rm.compactHeight ? 6 : 10);
        shellColumn.setPadding(padH + insetLeft, padTop + insetTop, padH + insetRight, padBottom + insetBottom);
    }

    private ResponsiveMetrics currentMetrics() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int widthDp = Math.round(dm.widthPixels / Math.max(0.5f, dm.density));
        int heightDp = Math.round(dm.heightPixels / Math.max(0.5f, dm.density));
        return ResponsiveMetrics.compute(
                widthDp, heightDp,
                PlanConfig.MIN_TOUCH_TARGET_DP,
                PlanConfig.RESOURCE_TIER,
                state.fontPreset == LauncherState.FontPreset.LARGE
        );
    }

    private ScreenHost newHost(ThemePalette pal, ResponsiveMetrics rm) {
        shownTpms = tpmsReadings.snapshot(SystemClock.elapsedRealtime(), caps.tpmsAppInstalled);
        return new ScreenHost(this, state, caps, pal, rm, this, lastStartupMs, shownTpms);
    }

    /** Updates only the tire card on Home, and only when what it shows has changed. */
    private void refreshTpms() {
        if (!resumed || inPipMode || contentSlot == null) return;
        if (tpmsReadings.snapshot(SystemClock.elapsedRealtime(), caps.tpmsAppInstalled).sameAs(shownTpms)) return;
        if (state.currentScreen == LauncherState.Screen.TPMS) {
            renderCurrentState();
            return;
        }
        View old = contentSlot.findViewWithTag(HomeScreen.TAG_TPMS_CARD);
        if (old == null || old.isPressed()) return;
        ViewGroup parent = (ViewGroup) old.getParent();
        int index = parent.indexOfChild(old);
        ViewGroup.LayoutParams lp = old.getLayoutParams();
        parent.removeViewAt(index);
        parent.addView(HomeScreen.buildTpmsStripCard(newHost(ThemePalette.of(state.theme), currentMetrics())), index, lp);
    }

    private void renderCurrentState() {
        if (shellColumn == null) return;
        ThemePalette pal = ThemePalette.of(state.theme);
        ResponsiveMetrics rm = currentMetrics();

        // Update instant backdrop gradient and async downsampled wallpaper
        rootFrame.setBackgroundColor(pal.bgBoot);
        GradientDrawable scrim = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{pal.wallpaperScrimTop, pal.wallpaperScrimBottom});
        scrimView.setBackground(scrim);
        wallpaperLoader.loadInto(this, wallpaperView, state.wallpaperId, rm.wallpaperMaxPx);

        // Update system bar appearance (edge-to-edge wallpaper with safe insets)
        int vis = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        if (!pal.dark) {
            vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        rootFrame.setSystemUiVisibility(vis);
        getWindow().setNavigationBarColor(pal.dark ? 0xFF0C1011 : 0xFFE3EAE8);

        // Keep the scroll position when the same screen is only being refreshed.
        ScrollView oldScroll = renderedScreen == state.currentScreen ? findScroll(contentSlot) : null;
        final int restoreY = oldScroll != null ? oldScroll.getScrollY() : 0;
        renderedScreen = state.currentScreen;
        renderedMusicActive = caps.isMusicActive();

        shellColumn.removeAllViews();
        contentSlot = null;
        applyShellPadding();

        if (inPipMode) {
            renderCompactPipView(pal, rm);
            return;
        }

        ScreenHost host = newHost(pal, rm);
        String clockText = formatClock();
        String dateText = formatDateVi();

        // 1. Top status header
        shellColumn.addView(buildHeader(host, clockText, dateText));
        shellColumn.addView(UiFactory.vSpacer(this, rm.compactHeight ? 6 : 10));

        // 2. Main screen content slot
        contentSlot = new FrameLayout(this);
        View screenView = scrollIfNeeded(buildScreenView(host, clockText, dateText));
        contentSlot.addView(screenView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        shellColumn.addView(contentSlot, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // 3. Bottom 3-pill Material 3 automotive dock (Trang chủ | Ứng dụng | Cài đặt)
        shellColumn.addView(UiFactory.vSpacer(this, rm.compactHeight ? 8 : 12));
        shellColumn.addView(buildDock(host));

        final ScrollView newScroll = restoreY > 0 ? findScroll(contentSlot) : null;
        if (newScroll != null) {
            newScroll.post(new Runnable() {
                @Override public void run() { newScroll.scrollTo(0, restoreY); }
            });
        }
    }

    /**
     * Short displays (800x480, 1024x600) cannot always fit a whole screen. A filled viewport keeps the
     * weighted layout when it fits and scrolls instead of clipping buttons when it does not.
     */
    private View scrollIfNeeded(View screen) {
        if (findScroll(screen) != null) return screen;
        stretchRowSpacers(screen);
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setScrollbarFadingEnabled(false);
        sv.addView(screen, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    /**
     * In a row of full-height columns, one 1px-high spacer makes LinearLayout report a 1px natural height,
     * which would hide the overflow from the ScrollView. Let those spacers match the row instead.
     */
    private static void stretchRowSpacers(View view) {
        if (!(view instanceof ViewGroup)) return;
        ViewGroup group = (ViewGroup) view;
        boolean fullHeightColumns = group instanceof LinearLayout
                && ((LinearLayout) group).getOrientation() == LinearLayout.HORIZONTAL;
        boolean anyColumn = false;
        for (int i = 0; i < group.getChildCount(); i++) {
            stretchRowSpacers(group.getChildAt(i));
            int h = group.getChildAt(i).getLayoutParams().height;
            if (h == ViewGroup.LayoutParams.MATCH_PARENT) anyColumn = true;
            else if (h != 1) fullHeightColumns = false;
        }
        if (!fullHeightColumns || !anyColumn) return;
        for (int i = 0; i < group.getChildCount(); i++) {
            group.getChildAt(i).getLayoutParams().height = ViewGroup.LayoutParams.MATCH_PARENT;
        }
    }

    private static ScrollView findScroll(View view) {
        if (view instanceof ScrollView) return (ScrollView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ScrollView found = findScroll(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void renderCompactPipView(ThemePalette pal, ResponsiveMetrics rm) {
        LinearLayout pip = UiFactory.card(this, pal, 16f, true);
        pip.setGravity(Gravity.CENTER);
        pip.setPadding(UiFactory.dp(this, 10), UiFactory.dp(this, 8), UiFactory.dp(this, 10), UiFactory.dp(this, 8));
        pip.addView(UiFactory.icon(this, R.drawable.ic_nav, 24, pal.primary));
        pip.addView(UiFactory.vSpacer(this, 4));
        headerClockView = UiFactory.title(this, formatClock(), 18f, pal.textPrimary, true);
        headerSubtitleView = null;
        pip.addView(headerClockView);
        pip.addView(UiFactory.body(this, "ScubyDrive PiP", 11f, pal.textSecondary));
        shellColumn.addView(pip, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
    }

    private View buildHeader(final ScreenHost host, String clockText, String dateText) {
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        int hdrH = rm.compactHeight ? 44 : (rm.heightDp >= 680 ? 56 : 48);
        hdr.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(this, hdrH)));

        // Optional back button on deep sub-screens (top-level starts flush-left with clock like 01-v6.jpg)
        if (state.currentScreen != LauncherState.Screen.HOME
                && state.currentScreen != LauncherState.Screen.APPS
                && state.currentScreen != LauncherState.Screen.SETTINGS) {
            LinearLayout backBtn = new LinearLayout(this);
            backBtn.setGravity(Gravity.CENTER);
            backBtn.setBackground(UiFactory.rippleRoundRect(this, pal.pillNeutralBg, pal.pillNeutralStroke,
                    1f, 999f, pal.rippleColor));
            backBtn.setLayoutParams(new LinearLayout.LayoutParams(UiFactory.dp(this, 44), UiFactory.dp(this, 44)));
            backBtn.setClickable(true);
            backBtn.setFocusable(true);
            backBtn.setContentDescription("Quay lại");
            backBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { goBack(); }
            });
            backBtn.addView(UiFactory.icon(this, R.drawable.ic_back, 20, pal.textPrimary));
            hdr.addView(backBtn);
            hdr.addView(UiFactory.hSpacer(this, 12));
        }

        headerClockView = UiFactory.title(this, clockText, rm.sp(rm.compactHeight ? 40f : 48f), pal.textPrimary, true);
        hdr.addView(headerClockView);
        hdr.addView(UiFactory.hSpacer(this, 16));

        String sub = headerTitleForScreen(dateText);
        headerSubtitleView = UiFactory.singleLine(
                UiFactory.title(this, sub, rm.sp(20f), pal.dark ? 0xFFE6ECEB : pal.textSecondary, false));
        hdr.addView(headerSubtitleView, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        // Build/bench details live in Settings; the header only shows what helps the driver.
        if (rm.widthDp >= 640) {
            String btText = (rm.widthDp >= 960 ? "Bluetooth · " : "BT · ")
                    + caps.bluetoothStatus();
            LinearLayout btPill = UiFactory.statusPill(this, btText, R.drawable.ic_bluetooth,
                    pal.pillNeutralBg, pal.pillNeutralStroke, pal.textPrimary,
                    pal.primary, rm.sp(15f),
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { navigate(LauncherState.Screen.BLUETOOTH); }
                    });
            btPill.setMinimumHeight(UiFactory.dp(this, 42));
            hdr.addView(btPill);
        }
        return hdr;
    }

    private View buildDock(ScreenHost host) {
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        int activeTab = state.dockTabIndex();

        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setBackground(UiFactory.roundRect(this, pal.dockBarBg, pal.cardStroke, 1f, 999f));
        int dPad = UiFactory.dp(this, 7);
        dock.setPadding(dPad, dPad, dPad, dPad);
        dock.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(this, rm.dockHeightDp)));

        dock.addView(dockTab(host, "Trang chủ",
                activeTab == 0 ? R.drawable.ic_home : R.drawable.ic_home_outline, activeTab == 0,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { navigate(LauncherState.Screen.HOME); }
                }), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        dock.addView(UiFactory.hSpacer(this, 12));
        dock.addView(dockTab(host, "Ứng dụng", R.drawable.ic_apps, activeTab == 1,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { navigate(LauncherState.Screen.APPS); }
                }), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        dock.addView(UiFactory.hSpacer(this, 12));
        dock.addView(dockTab(host, "Cài đặt",
                activeTab == 2 ? R.drawable.ic_settings : R.drawable.ic_settings_outline, activeTab == 2,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { navigate(LauncherState.Screen.SETTINGS); }
                }), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        return dock;
    }

    private View dockTab(ScreenHost host, String label, int iconRes, boolean active,
                         View.OnClickListener onClick) {
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout tab = new LinearLayout(this);
        tab.setOrientation(LinearLayout.HORIZONTAL);
        tab.setGravity(Gravity.CENTER);
        int bg = active ? pal.primary : pal.dockInactiveBg;
        int fg = active ? pal.onPrimary : pal.textPrimary;
        int iconTint = active ? pal.onPrimary : (label.equals("Cài đặt") ? pal.audioIconTint : pal.primary);
        tab.setBackground(UiFactory.rippleRoundRect(this, bg, active ? 0 : 0x1AFFFFFF,
                active ? 0f : 1f, 999f, pal.rippleColor));
        tab.setClickable(true);
        tab.setFocusable(true);
        tab.setContentDescription(label);
        tab.setOnClickListener(onClick);
        tab.addView(UiFactory.icon(this, iconRes, 24, iconTint));
        tab.addView(UiFactory.hSpacer(this, 10));
        tab.addView(UiFactory.singleLine(UiFactory.title(this, label, rm.sp(20.5f), fg, active)));
        return tab;
    }

    private View buildScreenView(ScreenHost host, String clockText, String dateText) {
        switch (state.currentScreen) {
            case APPS:
                return AppsScreen.build(host);
            case SETTINGS:
                return SettingsScreen.buildMain(host);
            case NAVIGATION:
                return NavigationScreen.build(host);
            case AUDIO_PLAYER:
                return AudioScreen.buildPlayer(host);
            case AUDIO_SOURCES:
                return AudioScreen.buildSources(host);
            case PHONE:
                return PhoneConnectScreen.buildPhone(host);
            case BLUETOOTH:
                return PhoneConnectScreen.buildBluetooth(host);
            case PHONE_CONNECTION:
                return PhoneConnectScreen.buildPhoneConnection(host);
            case CONNECTION_HELP:
                return PhoneConnectScreen.buildHelp(host);
            case TPMS:
                return TpmsScreen.build(host);
            case WALLPAPER_PICKER:
                return SettingsScreen.buildWallpaperPicker(host);
            case HOME_EDITOR:
                return SettingsScreen.buildHomeEditor(host);
            case APP_ORDER_EDITOR:
                return SettingsScreen.buildAppOrderEditor(host);
            case HOME:
            default:
                return HomeScreen.build(host, clockText, dateText);
        }
    }

    private String headerTitleForScreen(String dateText) {
        switch (state.currentScreen) {
            case HOME:
                return state.homePreset == LauncherState.HomePreset.MINIMAL ? "Chế độ tối giản" : dateText;
            case APPS: return dateText;
            case SETTINGS: return "Cài đặt";
            case NAVIGATION: return "Dẫn đường";
            case AUDIO_PLAYER: return "Trình phát nhạc";
            case AUDIO_SOURCES: return "Thư viện & Nguồn nhạc";
            case PHONE: return "Điện thoại Rảnh tay";
            case BLUETOOTH: return "Bluetooth";
            case PHONE_CONNECTION: return "Kết nối điện thoại";
            case CONNECTION_HELP: return "Trợ giúp kết nối";
            case TPMS: return "Áp suất lốp · Chỉ đọc";
            case WALLPAPER_PICKER: return "Chọn hình nền";
            case HOME_EDITOR: return "Chỉnh sửa màn hình chính";
            case APP_ORDER_EDITOR: return "Sắp xếp ứng dụng";
            default: return dateText;
        }
    }

    private void reportReadyOnce() {
        rootFrame.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                rootFrame.getViewTreeObserver().removeOnPreDrawListener(this);
                if (!startupReported) {
                    startupReported = true;
                    lastStartupMs = Math.max(1L, SystemClock.elapsedRealtime() - createStartMs);
                    Log.i(TAG, "first_frame_ms=" + lastStartupMs
                            + " screen=" + state.currentScreen.name()
                            + " api=" + Build.VERSION.SDK_INT
                            + " plan_tier=" + PlanConfig.RESOURCE_TIER);
                    try {
                        reportFullyDrawn();
                    } catch (RuntimeException ignored) {
                        // Some customized AHU builds restrict reportFullyDrawn.
                    }
                }
                return true;
            }
        });
    }

    private void applyScreenIntent(Intent intent) {
        if (intent == null) return;
        if (intent.hasCategory(Intent.CATEGORY_HOME)) state.currentScreen = LauncherState.Screen.HOME;
        String extra = intent.getStringExtra("screen");
        if (extra != null) {
            state.currentScreen = LauncherState.parseScreenExtra(extra);
        }
        String preset = intent.getStringExtra("preset");
        if (preset != null) {
            if ("media".equalsIgnoreCase(preset)) state.homePreset = LauncherState.HomePreset.MEDIA;
            else if ("minimal".equalsIgnoreCase(preset)) state.homePreset = LauncherState.HomePreset.MINIMAL;
            else if ("navigation".equalsIgnoreCase(preset)) state.homePreset = LauncherState.HomePreset.NAVIGATION;
        }
        String theme = intent.getStringExtra("theme");
        if (theme != null) {
            if ("light".equalsIgnoreCase(theme)) state.theme = LauncherState.ThemeMode.LIGHT;
            else if ("dark".equalsIgnoreCase(theme)) state.theme = LauncherState.ThemeMode.DARK;
        }
    }

    private void updateClockViews() {
        if (headerClockView != null) headerClockView.setText(formatClock());
        if (headerSubtitleView != null
                && (state.currentScreen == LauncherState.Screen.HOME
                    || state.currentScreen == LauncherState.Screen.APPS)) {
            if (state.homePreset != LauncherState.HomePreset.MINIMAL
                    || state.currentScreen == LauncherState.Screen.APPS) {
                headerSubtitleView.setText(formatDateVi());
            }
        }
        if (contentSlot != null) {
            View mc = contentSlot.findViewWithTag("minimal_clock");
            if (mc instanceof TextView) ((TextView) mc).setText(formatClock());
            View md = contentSlot.findViewWithTag("minimal_date");
            if (md instanceof TextView) ((TextView) md).setText(formatDateVi());
        }
    }

    private void scheduleNextMinuteTick() {
        clockHandler.removeCallbacks(clockTick);
        if (!resumed && !inPipMode) return;
        Calendar cal = Calendar.getInstance();
        long msToNextMin = (60L - cal.get(Calendar.SECOND)) * 1000L - cal.get(Calendar.MILLISECOND) + 50L;
        clockHandler.postDelayed(clockTick, Math.max(1000L, msToNextMin));
    }

    private String formatClock() {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
    }

    private String formatDateVi() {
        Calendar cal = Calendar.getInstance();
        String[] days = {"Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy"};
        String dow = days[cal.get(Calendar.DAY_OF_WEEK) - 1];
        return dow + ", " + cal.get(Calendar.DAY_OF_MONTH) + " tháng " + (cal.get(Calendar.MONTH) + 1);
    }

    private void loadPrefs() {
        try {
            state.theme = LauncherState.ThemeMode.valueOf(
                    prefs.getString("theme", LauncherState.ThemeMode.DARK.name()));
        } catch (IllegalArgumentException ignored) { state.theme = LauncherState.ThemeMode.DARK; }
        try {
            state.fontPreset = LauncherState.FontPreset.valueOf(
                    prefs.getString("font", LauncherState.FontPreset.NORMAL.name()));
        } catch (IllegalArgumentException ignored) { state.fontPreset = LauncherState.FontPreset.NORMAL; }
        try {
            state.homePreset = LauncherState.HomePreset.valueOf(
                    prefs.getString("preset", LauncherState.HomePreset.NAVIGATION.name()));
        } catch (IllegalArgumentException ignored) { state.homePreset = LauncherState.HomePreset.NAVIGATION; }
        try {
            state.wallpaperId = LauncherState.WallpaperId.valueOf(
                    prefs.getString("wallpaper", LauncherState.WallpaperId.COAST.name()));
        } catch (IllegalArgumentException ignored) { state.wallpaperId = LauncherState.WallpaperId.COAST; }
        state.showStatusStrip = prefs.getBoolean("show_strip", true);
        state.showTpmsCard = prefs.getBoolean("show_tpms", true);
        state.showProjectionCard = prefs.getBoolean("show_proj", true);
        state.setPreferredAudioId(prefs.getString("audio_id", "youtube_music"));
        state.setAppOrderCsv(prefs.getString("app_order", null));
    }

    private void savePrefs() {
        prefs.edit()
                .putString("theme", state.theme.name())
                .putString("font", state.fontPreset.name())
                .putString("preset", state.homePreset.name())
                .putString("wallpaper", state.wallpaperId.name())
                .putBoolean("show_strip", state.showStatusStrip)
                .putBoolean("show_tpms", state.showTpmsCard)
                .putBoolean("show_proj", state.showProjectionCard)
                .putString("audio_id", state.preferredAudioId)
                .putString("app_order", state.getAppOrderCsv())
                .apply();
    }

    // ScreenHost.Actions implementations
    @Override public void navigate(LauncherState.Screen screen) {
        state.currentScreen = screen;
        renderCurrentState();
    }

    @Override public void goBack() {
        LauncherState.Screen parent = state.parentScreen();
        state.currentScreen = parent != null ? parent : LauncherState.Screen.HOME;
        renderCurrentState();
    }

    @Override public void persistAndRerender() {
        savePrefs();
        renderCurrentState();
    }

    @Override public void applyTheme(LauncherState.ThemeMode mode) {
        state.theme = mode;
        persistAndRerender();
    }

    @Override public void applyFont(LauncherState.FontPreset preset) {
        state.fontPreset = preset;
        persistAndRerender();
    }

    @Override public void applyPreset(LauncherState.HomePreset preset) {
        state.homePreset = preset;
        persistAndRerender();
    }

    @Override public void applyWallpaper(LauncherState.WallpaperId id) {
        state.wallpaperId = id;
        persistAndRerender();
    }

    @Override public void resetAll() {
        state.resetAppearanceAndLayout();
        prefs.edit().clear().apply();
        renderCurrentState();
    }

    @Override public void requestPip() {
        if (!caps.isSystemPipSupported) {
            caps.toast("PiP hệ thống không khả dụng trên thiết bị này.");
            return;
        }
        try {
            PictureInPictureParams params = new PictureInPictureParams.Builder()
                    .setAspectRatio(new Rational(16, 10))
                    .build();
            enterPictureInPictureMode(params);
        } catch (IllegalStateException | SecurityException ex) {
            caps.toast("Hệ thống từ chối chế độ PiP.");
        }
    }

    @Override public void launchMaps() { caps.launchMaps(); }
    @Override public void launchVietmap() {
        caps.launchOrExplain(CapabilityPolicy.PKG_VIETMAP, "Chưa cài đặt Vietmap Live trên thiết bị này.");
    }
    @Override public void launchYouTube() {
        if (!caps.launchAllowlistedPackage(CapabilityPolicy.PKG_YOUTUBE_VANCED)) {
            caps.launchOrExplain(CapabilityPolicy.PKG_YOUTUBE, "Chưa cài đặt YouTube trên thiết bị này.");
        }
    }
    @Override public void launchStockLauncher() { caps.launchStockLauncher(); }
    @Override public void launchPreferredAudio() { caps.launchPreferredAudioApp(state.preferredAudioId); }
    @Override public void launchSpotify() {
        caps.launchOrExplain(CapabilityPolicy.PKG_SPOTIFY, "Chưa cài đặt Spotify trên thiết bị này.");
    }
    @Override public void launchYouTubeMusic() {
        caps.launchOrExplain(CapabilityPolicy.PKG_YOUTUBE_MUSIC, "Chưa cài đặt YouTube Music trên thiết bị này.");
    }
    @Override public void launchLocalMusic() { caps.launchMusicCategory(); }
    @Override public void launchAndroidAuto() {
        cancelPendingProjection();
        if (!caps.openHeadunitInstalled) {
            caps.launchOrExplain(CapabilityPolicy.PKG_ANDROID_AUTO, "Chưa cài Android Auto trên thiết bị này.");
            return;
        }
        caps.refreshPhones();
        List<BluetoothPhones.Phone> phones = caps.androidPhones();
        if (phones.size() > 1) {
            chooseAndroidPhone(phones);
        } else {
            // A running session keeps its phone; only a fresh start needs to be told which one.
            boolean fresh = phones.size() == 1 && !ProjectionSwitch.mayAndroidAutoBeRunning();
            startAndroidAuto(fresh ? phones.get(0).address : null);
        }
    }

    private void chooseAndroidPhone(List<BluetoothPhones.Phone> phones) {
        ThemePalette pal = ThemePalette.of(state.theme);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = UiFactory.dp(this, 16);
        list.setPadding(pad, pad, pad, pad);
        list.setBackground(UiFactory.roundRect(this, pal.cardElevated, pal.cardStroke, 1f, 24f));
        list.addView(UiFactory.title(this, "Chọn điện thoại", 22f, pal.textPrimary, true));
        for (final BluetoothPhones.Phone phone : phones) {
            list.addView(UiFactory.vSpacer(this, 10));
            list.addView(UiFactory.pillButton(this, pal, currentMetrics(), phone.name, 0, true, 18f,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            closePhoneChooser();
                            startAndroidAuto(phone.address);
                        }
                    }));
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        phoneChooser = new AlertDialog.Builder(this).setView(scroll).create();
        if (phoneChooser.getWindow() != null) {
            phoneChooser.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        phoneChooser.show();
    }

    private void closePhoneChooser() {
        if (phoneChooser != null) phoneChooser.dismiss();
        phoneChooser = null;
    }

    private void startAndroidAuto(String address) {
        androidAutoPhone = address;
        if (ProjectionSwitch.stopCarPlay()) {
            caps.toast("Đang chuyển sang Android Auto…");
            clockHandler.postDelayed(openAndroidAuto, PROJECTION_RELEASE_MS);
        } else {
            if (caps.diplayInstalled && !ProjectionSwitch.canSeeCarPlay()) {
                caps.toast("Nếu CarPlay đang chạy, hãy ngắt CarPlay trước.");
            }
            openAndroidAuto.run();
        }
    }
    @Override public void launchCarPlay() {
        cancelPendingProjection();
        if (!caps.diplayInstalled) {
            caps.toast("Chưa cài CarPlay trên thiết bị này.");
        } else if (ProjectionSwitch.showCarPlay()) {
            return;
        } else if (!caps.openHeadunitInstalled || !ProjectionSwitch.mayAndroidAutoBeRunning()) {
            openCarPlay.run();
        } else {
            ProjectionSwitch.stopAndroidAuto(this);
            caps.toast("Đang mở CarPlay…");
            clockHandler.postDelayed(openCarPlay, PROJECTION_RELEASE_MS);
        }
    }

    private void cancelPendingProjection() {
        closePhoneChooser();
        clockHandler.removeCallbacks(openCarPlay);
        clockHandler.removeCallbacks(openAndroidAuto);
    }
    @Override public void openTpms() {
        if (!caps.launchAllowlistedPackage(CapabilityPolicy.PKG_TPMS)) navigate(LauncherState.Screen.TPMS);
    }
    @Override public void launchDialer() { caps.launchDialer(); }
    @Override public void launchBluetoothSettings() { caps.launchBluetoothSettings(); }
    @Override public void sendMediaKey(int keyCode) {
        caps.sendMediaKey(keyCode);
        // Playback changes arrive through playbackCallback; this only covers players that report late.
        clockHandler.removeCallbacks(musicCheck);
        clockHandler.postDelayed(musicCheck, 1000L);
    }

    private void refreshMusicState() {
        if (resumed && !inPipMode && renderedMusicActive != caps.isMusicActive()
                && (state.currentScreen == LauncherState.Screen.HOME
                || state.currentScreen == LauncherState.Screen.AUDIO_PLAYER)) {
            renderCurrentState();
        }
    }
}
