package com.scubydrive.launcher.platform;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.CallPill;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;

/**
 * ScubyDrive's call bar over any app, in place of the head unit's own call box. The unit's app is not changed:
 * its box is shrunk by tapping the caller row, its small button is dragged to the empty middle of the top edge,
 * and both are done as the driver could. If any step fails, the unit's box stays in view and usable.
 * Nothing opens over the reversing or 360 camera.
 * It also keeps phone music playing while another app is in front, see {@link CarMusicMode}.
 */
public final class CallBox extends AccessibilityService {
    private static final String TAG = "ScubyDriveCallBox";
    private static final String CALLER_ROW = CapabilityPolicy.PKG_CAR_APP + ":id/bt_call_lv";
    private static final long TICK_MS = 1000L;
    /** After answering, the bar gives the screen back to the map. */
    private static final long ACTIVE_BAR_MS = 6000L;
    private static final long OPEN_LIMIT_MS = 4000L;
    private static final long MUSIC_VISIT_MS = 1700L;
    private static final int MAX_TRIES = 3;
    private static final int COVER_EDGE_PX = 6;
    /** Left edge of the parked button as a share of the screen: right of the date, left of the Bluetooth name. */
    private static final float PARK_X = 0.5f;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private WindowManager windows;
    private PhoneCalls calls;
    private PhoneCalls.State shownState = PhoneCalls.State.IDLE;
    private long stateSince;
    private int shrinkTries;
    private int parkTries;
    private boolean gestureRunning;
    /** The unit's small button. */
    private Rect button;
    /** The driver asked for the unit's box, for its keypad. */
    private boolean carBoxWanted;
    private boolean carBoxSeen;
    private long carBoxAskedAt;
    /** Null until the driver holds the button. */
    private Boolean barChoice;
    private String choiceFront = "";
    private View cover;
    private Rect coverAt;
    private View bar;
    private String barKey = "";

    private NowPlaying player;
    private final CarMusicMode carMusic = new CarMusicMode();
    /** App to return to after the unit's music screen. */
    private Intent returnTo;

    private final Runnable leaveCarMusic = new Runnable() {
        @Override public void run() {
            // The driver may have gone elsewhere meanwhile.
            if (CapabilityPolicy.PKG_CAR_APP.equals(frontApp())) startActivity(returnTo);
        }
    };

    private final Runnable tick = new Runnable() {
        @Override public void run() { update(); }
    };

    @Override
    protected void onServiceConnected() {
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        UiFactory.initFonts(this);
        if (calls != null) return;
        calls = new PhoneCalls(this, new PhoneCalls.Listener() {
            @Override public void onCallChanged() { update(); }
        });
        calls.start();
        player = new NowPlaying(this, handler, new NowPlaying.Listener() {
            @Override public void onTrackChanged() {
                if (carMusic.wasCut(CallBox.this, player)) enterCarMusicMode();
            }
        });
        player.start();
        CarMusicMode.expectPhoneSound(this);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (calls != null && calls.state() != PhoneCalls.State.IDLE) update();
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(leaveCarMusic);
        if (calls != null) calls.stop();
        if (player != null) player.stop();
        clear();
        super.onDestroy();
    }

    private void update() {
        handler.removeCallbacks(tick);
        PhoneCalls.State state = calls.state();
        long now = SystemClock.elapsedRealtime();
        if (state == PhoneCalls.State.IDLE) {
            clear();
            button = null;
            shrinkTries = 0;
            parkTries = 0;
            carBoxWanted = false;
            barChoice = null;
            shownState = state;
            return;
        }
        handler.postDelayed(tick, TICK_MS);
        if (state != shownState) {
            shownState = state;
            stateSince = now;
            barChoice = null;
        }
        if (gestureRunning) return;

        AccessibilityNodeInfo callerRow = null;
        Rect small = null;
        String front = null;
        boolean camera = false;
        DisplayMetrics screen = getResources().getDisplayMetrics();
        for (AccessibilityWindowInfo window : getWindows()) {
            if (window.getType() == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) continue;
            Rect bounds = new Rect();
            window.getBoundsInScreen(bounds);
            AccessibilityNodeInfo root = window.getRoot();
            String pkg = packageOf(root);
            boolean app = window.getType() == AccessibilityWindowInfo.TYPE_APPLICATION;
            if (app && window.isActive()) front = pkg;
            if (mayBeCamera(window, pkg)) camera = true;
            if (app || !CapabilityPolicy.PKG_CAR_APP.equals(pkg)) continue;
            for (AccessibilityNodeInfo found : root.findAccessibilityNodeInfosByViewId(CALLER_ROW)) {
                if (found.isVisibleToUser() && found.isClickable()) callerRow = found;
            }
            int limit = UiFactory.dp(this, 90);
            if (bounds.width() > 40 && bounds.width() < limit && bounds.height() > 40 && bounds.height() < limit) {
                small = bounds;
            }
        }

        if (callerRow != null) {
            hideCover();
            hideBar();
            if (carBoxWanted) {
                carBoxSeen = true;
            } else if (shrinkTries < MAX_TRIES) {
                shrinkTries++;
                callerRow.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                handler.removeCallbacks(tick);
                handler.postDelayed(tick, 250L);
            }
            return;
        }
        if (carBoxWanted) {
            // Closed again by the driver, or it never opened.
            if (!carBoxSeen && now - carBoxAskedAt < OPEN_LIMIT_MS) return;
            carBoxWanted = false;
            shrinkTries = 0;
        }
        if (small != null) button = small;
        if (button == null) {
            clear();
            return;
        }
        if (!camera && cover == null && parkTries < MAX_TRIES && !isParked(screen)) {
            parkTries++;
            park(screen);
            return;
        }
        showCover();
        // Opening or closing the bar by hand counts only for the app it was done in.
        if (front != null && !front.equals(choiceFront)) {
            choiceFront = front;
            barChoice = null;
        }
        boolean open = barChoice != null ? barChoice
                : !CapabilityPolicy.hasOwnCallButtons(front == null ? "" : front)
                && (state == PhoneCalls.State.RINGING || now - stateSince < ACTIVE_BAR_MS);
        if (open && !camera) showBar(state, now);
        else hideBar();
    }

    /**
     * Phone music was cut while another app is in front. ScubyDrive's own screen does this for itself, CarPlay and
     * Android Auto carry their own sound, and the camera and calls are never interrupted.
     */
    private void enterCarMusicMode() {
        String front = frontApp();
        if (front == null || CapabilityPolicy.PKG_CAR_APP.equals(front) || CapabilityPolicy.hasOwnCallButtons(front)
                || calls.state() != PhoneCalls.State.IDLE) return;
        returnTo = getPackageManager().getLaunchIntentForPackage(front);
        if (returnTo == null || !DeviceCapabilities.openCarBluetoothMusic(this)) return;
        CarMusicMode.entered();
        handler.removeCallbacks(leaveCarMusic);
        handler.postDelayed(leaveCarMusic, MUSIC_VISIT_MS);
    }

    /** Null while the camera or an unknown large window is open. */
    private String frontApp() {
        String front = null;
        for (AccessibilityWindowInfo window : getWindows()) {
            if (window.getType() == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY) continue;
            String pkg = packageOf(window.getRoot());
            if (mayBeCamera(window, pkg)) return null;
            if (window.getType() == AccessibilityWindowInfo.TYPE_APPLICATION && window.isActive()) front = pkg;
        }
        return front == null || front.isEmpty() ? null : front;
    }

    private static String packageOf(AccessibilityNodeInfo root) {
        return root == null || root.getPackageName() == null ? "" : root.getPackageName().toString();
    }

    /** The camera is an app or a large window of the unit's own software; unknown large windows count too. */
    private boolean mayBeCamera(AccessibilityWindowInfo window, String pkg) {
        if (CapabilityPolicy.PKG_CAR_CAMERA.equals(pkg)) return true;
        if (window.getType() == AccessibilityWindowInfo.TYPE_APPLICATION) return false;
        Rect bounds = new Rect();
        window.getBoundsInScreen(bounds);
        DisplayMetrics screen = getResources().getDisplayMetrics();
        return (long) bounds.width() * bounds.height() > (long) screen.widthPixels * screen.heightPixels / 2;
    }

    private boolean isParked(DisplayMetrics screen) {
        return Math.abs(button.left - screen.widthPixels * PARK_X) < 12
                && button.top < UiFactory.dp(this, 40); // Below the status bar in some apps.
    }

    private void park(DisplayMetrics screen) {
        Path path = new Path();
        path.moveTo(button.centerX(), button.centerY());
        path.lineTo(screen.widthPixels * PARK_X + button.width() / 2f, button.height() / 2f);
        run(path, 350L);
    }

    /** The unit's button opens its box on a plain tap; ScubyDrive's own views must be out of the way first. */
    private void openCarBox() {
        if (button == null) return;
        clear();
        carBoxWanted = true;
        carBoxSeen = false;
        carBoxAskedAt = SystemClock.elapsedRealtime();
        gestureRunning = true;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (button == null) {
                    gestureRunning = false;
                    return;
                }
                Path path = new Path();
                path.moveTo(button.centerX(), button.centerY());
                CallBox.this.run(path, 60L);
            }
        }, 150L);
    }

    private void run(Path path, long durationMs) {
        gestureRunning = true;
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0L, durationMs)).build();
        boolean sent = dispatchGesture(gesture, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription description) { gestureEnded(); }

            @Override public void onCancelled(GestureDescription description) { gestureEnded(); }
        }, handler);
        if (!sent) gestureEnded();
    }

    private void gestureEnded() {
        gestureRunning = false;
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 200L);
    }

    /** A tap does nothing by design, so the button is hard to press by accident. */
    private void showCover() {
        Rect at = new Rect(button);
        at.inset(-COVER_EDGE_PX, -COVER_EDGE_PX);
        if (cover != null && at.equals(coverAt)) return;
        clear();
        ThemePalette pal = palette();
        LinearLayout view = new LinearLayout(this);
        view.setGravity(Gravity.CENTER);
        view.setBackground(UiFactory.roundRect(this, CallPill.surface(pal), pal.cardStroke, 1f, 13f));
        view.addView(UiFactory.icon(this, R.drawable.ic_phone, 24, pal.phoneIconTint));
        view.setContentDescription("Giữ để mở khung gọi");
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Toast.makeText(CallBox.this, "Giữ lâu để mở khung gọi", Toast.LENGTH_SHORT).show();
            }
        });
        view.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                barChoice = bar == null;
                update();
                return true;
            }
        });
        if (add(view, at.left, at.top, at.width(), at.height())) {
            cover = view;
            coverAt = at;
        }
    }

    private void showBar(PhoneCalls.State state, long now) {
        long seconds = calls.activeSince == 0L ? -1L : (now - calls.activeSince) / 1000L;
        String detail = state == PhoneCalls.State.RINGING ? "Cuộc gọi đến"
                : seconds < 0 ? "Đang gọi" : String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
        SharedPreferences prefs = getSharedPreferences(CapabilityPolicy.PREFS, MODE_PRIVATE);
        String key = state + calls.number + detail + prefs.getString("theme", "") + prefs.getString("font", "");
        if (bar != null && key.equals(barKey)) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        ResponsiveMetrics rm = ResponsiveMetrics.compute(Math.round(dm.widthPixels / dm.density),
                Math.round(dm.heightPixels / dm.density), 48, "",
                LauncherState.FontPreset.LARGE.name().equals(prefs.getString("font", "")));
        ThemePalette pal = palette();
        View content = CallPill.build(this, pal, rm, calls, "", detail,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { calls.answer(); }
                },
                new View.OnClickListener() {
                    @Override public void onClick(View v) { calls.hangUp(); }
                },
                CallPill.iconButton(this, pal, R.drawable.ic_apps, "Bàn phím của xe", new View.OnClickListener() {
                    @Override public void onClick(View v) { openCarBox(); }
                }));
        if (bar == null) {
            LinearLayout frame = new LinearLayout(this);
            int margin = UiFactory.dp(this, 10);
            int top = isParked(dm) ? coverAt.top : UiFactory.dp(this, 4);
            if (!add(frame, margin, top, dm.widthPixels - 2 * margin,
                    WindowManager.LayoutParams.WRAP_CONTENT)) return;
            bar = frame;
        }
        LinearLayout frame = (LinearLayout) bar;
        frame.removeAllViews();
        frame.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, coverAt.height())); // Exactly hides the parked button.
        barKey = key;
    }

    private boolean add(View view, int x, int y, int width, int height) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(width, height,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = x;
        lp.y = y;
        lp.setTitle("ScubyDrive call");
        try {
            windows.addView(view, lp);
            return true;
        } catch (RuntimeException ex) {
            Log.w(TAG, "Call bar not shown: " + ex.getClass().getSimpleName());
            return false;
        }
    }

    private ThemePalette palette() {
        String theme = getSharedPreferences(CapabilityPolicy.PREFS, MODE_PRIVATE).getString("theme", "");
        return ThemePalette.of(LauncherState.ThemeMode.LIGHT.name().equals(theme)
                ? LauncherState.ThemeMode.LIGHT : LauncherState.ThemeMode.DARK);
    }

    private void clear() {
        hideCover();
        hideBar();
    }

    private void hideCover() {
        if (cover != null) windows.removeView(cover);
        cover = null;
    }

    private void hideBar() {
        if (bar != null) windows.removeView(bar);
        bar = null;
        barKey = "";
    }
}
