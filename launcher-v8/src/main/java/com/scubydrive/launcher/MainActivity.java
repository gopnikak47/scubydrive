package com.scubydrive.launcher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PictureInPictureParams;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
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
import android.view.KeyEvent;
import android.view.MotionEvent;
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
import com.scubydrive.launcher.model.AutoProjection;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.model.TpmsReadings;
import com.scubydrive.launcher.platform.BluetoothDevices;
import com.scubydrive.launcher.platform.BluetoothPhones;
import com.scubydrive.launcher.platform.CarMusicMode;
import com.scubydrive.launcher.platform.DeviceCapabilities;
import com.scubydrive.launcher.platform.NetworkStatus;
import com.scubydrive.launcher.platform.NowPlaying;
import com.scubydrive.launcher.platform.PhoneCalls;
import com.scubydrive.launcher.platform.ProjectionSwitch;
import com.scubydrive.launcher.platform.TpmsLogReader;
import com.scubydrive.launcher.ui.CallPill;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.SignalView;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;
import com.scubydrive.launcher.ui.WallpaperLoader;
import com.scubydrive.launcher.ui.screens.AppsScreen;
import com.scubydrive.launcher.ui.screens.BluetoothScreen;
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
    private static final String STATE_SCREEN = "current_screen";
    private static final long TPMS_CHECK_MS = 5000L;
    /** Time for the projection app being closed to release Wi-Fi Direct. */
    private static final long PROJECTION_RELEASE_MS = 1500L;
    /** Bluetooth reports a phone slightly before its state can be read back. */
    private static final long PHONE_SETTLE_MS = 700L;
    /** How long a visited app stays on screen before ScubyDrive returns. */
    private static final long VISIT_MS = 1200L;
    /** Return even when the visited app never covered the whole screen. */
    private static final long VISIT_LIMIT_MS = 6000L;
    /** The tire app was seen to need about 50 s from its start to the first value. */
    private static final long TPMS_WAKE_MS = 60000L;
    private static final int MAX_TPMS_WAKES = 3;
    private static final long AUTO_CHECK_MS = 1000L;
    /** A phone that connects later than this after the start is left to the driver. */
    private static final long AUTO_WINDOW_MS = 10 * 60 * 1000L;
    /** While starting, the head unit goes Home once more, about 9 s after ScubyDrive; it would push the projection away. */
    private static final long BOOT_HOME_WAIT_MS = 12000L;
    /** If that happens anyway, the projection is brought back. */
    private static final long BOOT_SETTLE_MS = 180000L;
    private static final long PUSHED_OUT_MS = 30000L;
    private static final int MAX_AUTO_RETURNS = 5;
    private static final int REQUEST_SEARCH = 1;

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
            wakeTpmsIfSilent();
            clockHandler.postDelayed(this, TPMS_CHECK_MS);
        }
    };

    private final Runnable autoProjectionCheck = new Runnable() {
        @Override
        public void run() {
            if (!autoProjectionPending) return;
            openProjectionWhenReady();
            clockHandler.postDelayed(this, AUTO_CHECK_MS);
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

    private NowPlaying nowPlaying;
    private NetworkStatus network;
    private PhoneCalls calls;
    private View networkButton;
    private String shownCall = "";
    private BluetoothDevices devices;
    private boolean searchOnResume;
    private boolean autoProjectionPending;
    private long phoneSeenAt;
    /** 0 unless ScubyDrive opened a projection by itself and the driver has not touched the screen since. */
    private long autoOpenedAt;
    private int autoReturns;
    private long createdAt;
    private boolean homeAgain;
    private boolean visiting;
    private int tpmsWakes;
    private long tpmsWokenAt;
    private final CarMusicMode carMusic = new CarMusicMode();

    private final Runnable endVisit = new Runnable() {
        @Override public void run() {
            startActivity(new Intent(MainActivity.this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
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

        prefs = getSharedPreferences(CapabilityPolicy.PREFS, MODE_PRIVATE);
        createdAt = SystemClock.elapsedRealtime();
        caps = new DeviceCapabilities(this);
        tpmsReader = new TpmsLogReader(this, clockHandler, new TpmsLogReader.Listener() {
            @Override public void onTpmsLine(String line) {
                if (tpmsReadings.accept(line, SystemClock.elapsedRealtime())) refreshTpms();
            }
        });
        nowPlaying = new NowPlaying(this, clockHandler, new NowPlaying.Listener() {
            @Override public void onTrackChanged() {
                if (carMusic.wasCut(MainActivity.this, nowPlaying) && resumed) enterCarMusicMode();
                if (showsMusic()) renderCurrentState();
            }
        });
        network = new NetworkStatus(this, clockHandler, new NetworkStatus.Listener() {
            @Override public void onNetworkChanged() { refreshNetwork(); }
        });
        calls = new PhoneCalls(this, new PhoneCalls.Listener() {
            @Override public void onCallChanged() {
                if (!callKey().equals(shownCall)) renderCurrentState();
            }
        });
        devices = new BluetoothDevices(this, clockHandler, new BluetoothDevices.Listener() {
            @Override public void onDevicesChanged() {
                caps.refreshPhones();
                if (state.currentScreen == LauncherState.Screen.BLUETOOTH) renderCurrentState();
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
        // Kept until onDestroy, so a call that starts behind another app is known on return.
        calls.start();
        reportReadyOnce();
    }

    @Override
    protected void onDestroy() {
        calls.stop();
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homeAgain = true;
        setIntent(intent);
        applyScreenIntent(intent);
        renderCurrentState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        CarMusicMode.expectPhoneSound(this);
        visiting = false;
        clockHandler.removeCallbacks(endVisit);
        updateClockViews();
        scheduleNextMinuteTick();
        caps.watchPlayback(playbackCallback, clockHandler);
        IntentFilter phoneEvents = new IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED);
        phoneEvents.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        phoneEvents.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        registerReceiver(phoneReceiver, phoneEvents);
        network.start();
        nowPlaying.start();
        clockHandler.removeCallbacks(tpmsCheck);
        if (caps.tpmsAppInstalled && tpmsReader.isPermitted()) clockHandler.post(tpmsCheck);
        clockHandler.removeCallbacks(autoProjectionCheck);
        long sinceBoot = SystemClock.elapsedRealtime();
        if (autoOpenedAt != 0L && sinceBoot < BOOT_SETTLE_MS && sinceBoot - autoOpenedAt < PUSHED_OUT_MS
                && autoReturns < MAX_AUTO_RETURNS) {
            autoReturns++;
            autoProjectionPending = true;
        }
        clockHandler.post(autoProjectionCheck); // After the tire app was woken.
        if (firstResume) {
            // onCreate has just probed capabilities and rendered; do not build the UI twice.
            firstResume = false;
            return;
        }
        boolean capsChanged = caps.refresh();
        if (searchOnResume) {
            searchOnResume = false;
            syncBluetooth();
            searchDevices();
        }
        if (!inPipMode && (capsChanged || state.currentScreen == LauncherState.Screen.BLUETOOTH || renderedMusicActive != isPlaying())) {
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
        if (visiting) returnAfter(VISIT_MS);
        clockHandler.removeCallbacks(clockTick);
        super.onStop();
    }

    @Override
    protected void onPause() {
        cancelPendingProjection();
        resumed = false;
        if (visiting) returnAfter(VISIT_LIMIT_MS);
        caps.unwatchPlayback(playbackCallback);
        unregisterReceiver(phoneReceiver);
        devices.stop();
        network.stop();
        nowPlaying.stop();
        clockHandler.removeCallbacks(phoneCheck);
        clockHandler.removeCallbacks(tpmsCheck);
        clockHandler.removeCallbacks(autoProjectionCheck);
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
        return new ScreenHost(this, state, caps, pal, rm, this, lastStartupMs, shownTpms, nowPlaying.track());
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

        // The header takes over from Android's status bar; swiping down from the top still shows it for a moment.
        int vis = View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
        if (!pal.dark) {
            vis |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        rootFrame.setSystemUiVisibility(vis);
        getWindow().setNavigationBarColor(pal.dark ? 0xFF0C1011 : 0xFFE3EAE8);

        // Keep the scroll position when the same screen is only being refreshed.
        ScrollView oldScroll = renderedScreen == state.currentScreen ? findScroll(contentSlot) : null;
        final int restoreY = oldScroll != null ? oldScroll.getScrollY() : 0;
        renderedScreen = state.currentScreen;
        syncBluetooth();
        renderedMusicActive = isPlaying();

        shellColumn.removeAllViews();
        contentSlot = null;
        networkButton = null;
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

        addCallPill(rm, pal);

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
        pip.addView(UiFactory.body(this, "ScubyDrive", 11f, pal.textSecondary));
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
        if (rm.widthDp >= ResponsiveMetrics.HEADER_STATUS_MIN_DP) {
            hdr.addView(UiFactory.hSpacer(this, 12));
            LinearLayout btPill = UiFactory.statusPill(this, caps.bluetoothStatus(), R.drawable.ic_bluetooth,
                    pal.pillNeutralBg, pal.pillNeutralStroke, pal.textPrimary,
                    pal.primary, rm.sp(15f),
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { navigate(LauncherState.Screen.BLUETOOTH); }
                    });
            btPill.setMinimumHeight(UiFactory.dp(this, 42));
            hdr.addView(btPill);
        }

        LinearLayout wifi = new LinearLayout(this);
        wifi.setGravity(Gravity.CENTER);
        wifi.setBackground(UiFactory.rippleRoundRect(this, pal.pillNeutralBg, pal.pillNeutralStroke,
                1f, 999f, pal.rippleColor));
        wifi.setClickable(true);
        wifi.setFocusable(true);
        wifi.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { caps.launchWifiSettings(); }
        });
        wifi.addView(new SignalView(this, network, pal),
                new LinearLayout.LayoutParams(UiFactory.dp(this, 24), UiFactory.dp(this, 24)));
        hdr.addView(UiFactory.hSpacer(this, 10));
        hdr.addView(wifi, new LinearLayout.LayoutParams(UiFactory.dp(this, 44), UiFactory.dp(this, 42)));
        networkButton = wifi;
        refreshNetwork();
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
                return BluetoothScreen.build(host, devices, bluetoothActions);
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
            case AUDIO_PLAYER: return "Nghe nhạc";
            case AUDIO_SOURCES: return "Chọn nơi nghe nhạc";
            case PHONE: return "Điện thoại";
            case BLUETOOTH: return "Bluetooth";
            case PHONE_CONNECTION: return "Kết nối điện thoại";
            case CONNECTION_HELP: return "Trợ giúp kết nối";
            case TPMS: return "Áp suất lốp";
            case WALLPAPER_PICKER: return "Chọn hình nền";
            case HOME_EDITOR: return "Sắp xếp Trang chủ";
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
        state.autoProjection = AutoProjection.parse(prefs.getString("auto_projection", null));
        // Only the first ScubyDrive after the car starts may open a projection, not one that Android restarted.
        int boot = caps.bootCount();
        autoProjectionPending = boot != 0 && boot != prefs.getInt("auto_projection_boot", 0);
        prefs.edit().putInt("auto_projection_boot", boot).apply();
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
                .putString("auto_projection", state.autoProjection.name())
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

    @Override public void applyAutoProjection(AutoProjection choice) {
        state.autoProjection = choice;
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
        prefs.edit().clear().putInt("auto_projection_boot", caps.bootCount()).apply();
        savePrefs();
        renderCurrentState();
    }

    @Override public void requestPip() {
        if (!caps.isSystemPipSupported) {
            caps.toast("Xe này không thu nhỏ màn hình được.");
            return;
        }
        try {
            PictureInPictureParams params = new PictureInPictureParams.Builder()
                    .setAspectRatio(new Rational(16, 10))
                    .build();
            enterPictureInPictureMode(params);
        } catch (IllegalStateException | SecurityException ex) {
            caps.toast("Chưa thu nhỏ được. Hãy thử lại.");
        }
    }

    @Override public void launchMaps() { caps.launchMaps(); }
    @Override public void launchVietmap() {
        caps.launchOrExplain(CapabilityPolicy.PKG_VIETMAP, "Chưa cài đặt Vietmap Live.");
    }
    @Override public void launchYouTube() {
        if (!caps.launchAllowlistedPackage(CapabilityPolicy.PKG_YOUTUBE_VANCED)) {
            caps.launchOrExplain(CapabilityPolicy.PKG_YOUTUBE, "Chưa cài đặt YouTube.");
        }
    }
    @Override public void launchStockLauncher() { caps.launchStockLauncher(); }
    @Override public void launchPreferredAudio() {
        if (!nowPlaying.open()) caps.launchPreferredAudioApp(state.preferredAudioId);
    }
    @Override public void launchSpotify() {
        caps.launchOrExplain(CapabilityPolicy.PKG_SPOTIFY, "Chưa cài đặt Spotify.");
    }
    @Override public void launchYouTubeMusic() {
        caps.launchOrExplain(CapabilityPolicy.PKG_YOUTUBE_MUSIC, "Chưa cài đặt YouTube Music.");
    }
    @Override public void launchLocalMusic() { caps.launchMusicCategory(); }
    @Override public void launchAndroidAuto() {
        cancelPendingProjection();
        if (!caps.openHeadunitInstalled) {
            caps.launchOrExplain(CapabilityPolicy.PKG_ANDROID_AUTO, "Chưa cài Android Auto.");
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
            caps.toast("Chưa cài CarPlay.");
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
    @Override public void launchCamera360() { caps.launchCamera360(); }
    @Override public void launchDialer() { caps.launchDialer(); }
    @Override public void launchBluetoothSettings() { caps.launchBluetoothSettings(); }
    @Override public void sendMediaKey(int keyCode) {
        boolean play = keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && !isPlaying();
        carMusic.pausedHere = keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE && !play;
        // With no player to send the key to, the car's Bluetooth music screen starts the phone's music by itself.
        if (play && nowPlaying.track() == null && caps.isPhoneConnected() && !ProjectionSwitch.isProjecting()
                && enterCarMusicMode()) return;
        if (!nowPlaying.sendKey(keyCode)) caps.sendMediaKey(keyCode);
        // Playback changes arrive through playbackCallback; this only covers players that report late.
        clockHandler.removeCallbacks(musicCheck);
        clockHandler.postDelayed(musicCheck, 1000L);
    }

    private void refreshMusicState() {
        if (showsMusic() && renderedMusicActive != isPlaying()) renderCurrentState();
    }

    private boolean showsMusic() {
        return resumed && !inPipMode && (state.currentScreen == LauncherState.Screen.HOME
                || state.currentScreen == LauncherState.Screen.AUDIO_PLAYER);
    }

    private boolean isPlaying() {
        NowPlaying.Track track = nowPlaying.track();
        return track != null ? track.playing : caps.isMusicActive();
    }

    private void refreshNetwork() {
        if (networkButton == null) return;
        networkButton.setContentDescription(network.label());
        ((ViewGroup) networkButton).getChildAt(0).invalidate();
    }

    /** A row above the dock; the screen above it shrinks and scrolls, so nothing is covered. */
    private void addCallPill(ResponsiveMetrics rm, ThemePalette pal) {
        shownCall = callKey();
        if (calls.state() == PhoneCalls.State.IDLE) return;
        shellColumn.addView(UiFactory.vSpacer(this, 8));
        shellColumn.addView(CallPill.build(this, pal, rm, calls, caps.onlyPhoneName(),
                new View.OnClickListener() {
                    @Override public void onClick(View v) { calls.answer(); }
                },
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (!calls.hangUp()) caps.toast("Chưa tắt được. Hãy bấm trên điện thoại.");
                    }
                }), new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private String callKey() {
        return calls.state() + calls.number;
    }

    /** Shows another app just long enough for it to start its work, then returns here. */
    private void visit(boolean opened) {
        visiting = opened;
    }

    private void returnAfter(long delayMs) {
        clockHandler.removeCallbacks(endVisit);
        clockHandler.postDelayed(endVisit, delayMs);
    }

    private boolean enterCarMusicMode() {
        if (!caps.openCarBluetoothMusic()) return false;
        CarMusicMode.entered();
        visit(true);
        return true;
    }

    /** The tire app reads its sensors in the background, but only once something has started it. */
    private void wakeTpmsIfSilent() {
        long now = SystemClock.elapsedRealtime();
        if (tpmsReadings.snapshot(now, true).available) {
            tpmsWakes = 0;
        } else if (tpmsWakes < MAX_TPMS_WAKES && (tpmsWakes == 0 || now - tpmsWokenAt >= TPMS_WAKE_MS)) {
            tpmsWakes++;
            tpmsWokenAt = now;
            caps.wakeTpms();
        }
    }

    /** Any touch means the driver has taken over. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        autoProjectionPending = false;
        autoOpenedAt = 0L;
        return super.dispatchTouchEvent(event);
    }

    private void openProjectionWhenReady() {
        long now = SystemClock.elapsedRealtime();
        if (now > AUTO_WINDOW_MS || state.autoProjection == AutoProjection.OFF) {
            autoProjectionPending = false;
            return;
        }
        boolean carPlay = caps.diplayInstalled && caps.isIphoneConnected();
        boolean androidAuto = caps.openHeadunitInstalled && !caps.androidPhones().isEmpty();
        if (!carPlay && !androidAuto) {
            phoneSeenAt = 0L;
            return;
        }
        if (phoneSeenAt == 0L) phoneSeenAt = now;
        if (!homeAgain && createdAt < BOOT_SETTLE_MS && now - createdAt < BOOT_HOME_WAIT_MS) return;
        if (visiting || inPipMode || calls.state() != PhoneCalls.State.IDLE) return;
        AutoProjection open = state.autoProjection.choose(carPlay, androidAuto, now - phoneSeenAt);
        if (open == AutoProjection.OFF) return;
        autoProjectionPending = false;
        autoOpenedAt = now;
        if (open == AutoProjection.CARPLAY) launchCarPlay();
        else launchAndroidAuto();
    }

    private void syncBluetooth() {
        if (resumed && !inPipMode && state.currentScreen == LauncherState.Screen.BLUETOOTH) devices.start();
        else devices.stop();
    }

    private void searchDevices() {
        if (devices.isSearching()) {
            devices.stopSearch();
        } else if (!devices.maySearch()) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_SEARCH);
        } else if (!devices.search()) {
            caps.toast("Chưa tìm được. Hãy tắt Bluetooth rồi bật lại.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        if (requestCode != REQUEST_SEARCH) return;
        if (devices.maySearch()) searchOnResume = true;
        else caps.toast("Cần bấm Cho phép để tìm thiết bị ở gần.");
    }

    private void confirmForget(final BluetoothDevices.Item item) {
        new AlertDialog.Builder(this)
                .setTitle("Xóa " + item.name + "?")
                .setMessage("Muốn dùng lại, bạn cần thêm thiết bị này từ đầu.")
                .setNegativeButton("Giữ lại", null)
                .setPositiveButton("Xóa", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        if (!devices.forget(item.address)) {
                            caps.toast("Chưa xóa được. Hãy thử trong Cài đặt Bluetooth của xe.");
                        }
                    }
                }).show();
    }

    private final BluetoothScreen.Actions bluetoothActions = new BluetoothScreen.Actions() {
        @Override public void turnOn() {
            if (!devices.turnOn()) caps.launchBluetoothSettings();
        }

        @Override public void search() { searchDevices(); }

        @Override public void add(BluetoothDevices.Item item) {
            if (!devices.pair(item.address)) caps.toast("Chưa thêm được. Hãy chọn tên xe trên điện thoại.");
        }

        @Override public void connect(BluetoothDevices.Item item) {
            caps.toast(devices.connect(item.address) ? "Đang kết nối " + item.name + "…"
                    : "Hãy mở Bluetooth trên " + item.name + " và chọn tên xe.");
        }

        @Override public void forget(BluetoothDevices.Item item) { confirmForget(item); }
    };
}
