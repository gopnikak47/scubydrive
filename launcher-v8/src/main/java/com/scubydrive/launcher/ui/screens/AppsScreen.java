package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;

import java.util.List;

/** Native V8 App Drawer matching ScubyDrive V6 4x2 landscape card grid (ref: 05-v6.jpg). */
public final class AppsScreen {
    private AppsScreen() {}

    public static View build(final ScreenHost host) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;
        List<String> order = host.state.getAppOrder();
        int cols = rm.appGridColumns;
        int rows = (order.size() + cols - 1) / cols;

        if (!rm.landscape || rm.compactHeight) {
            ScrollView sv = new ScrollView(ctx);
            sv.setFillViewport(true);
            sv.setVerticalScrollBarEnabled(false);
            LinearLayout grid = new LinearLayout(ctx);
            grid.setOrientation(LinearLayout.VERTICAL);
            populateRows(host, grid, order, cols, rows, false);
            sv.addView(grid);
            return sv;
        }

        LinearLayout grid = new LinearLayout(ctx);
        grid.setOrientation(LinearLayout.VERTICAL);
        populateRows(host, grid, order, cols, rows, true);
        return grid;
    }

    private static void populateRows(ScreenHost host, LinearLayout container,
                                     List<String> order, int cols, int rows, boolean fillHeight) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;
        for (int r = 0; r < rows; r++) {
            if (r > 0) container.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = fillHeight
                    ? new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
                    : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 136));
            row.setLayoutParams(rowLp);

            for (int c = 0; c < cols; c++) {
                if (c > 0) row.addView(UiFactory.hSpacer(ctx, rm.gapDp));
                int idx = r * cols + c;
                if (idx < order.size()) {
                    row.addView(buildTile(host, order.get(idx)),
                            UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
                } else {
                    row.addView(new View(ctx), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
                }
            }
            container.addView(row);
        }
    }

    public static String titleForSlot(String id) {
        switch (id) {
            case "maps": return "Maps";
            case "youtube_music": return "YouTube Music";
            case "phone": return "Điện thoại";
            case "bluetooth": return "Bluetooth";
            case "android_auto": return "Android Auto";
            case "apple_carplay": return "Apple CarPlay";
            case "tpms": return "Áp suất lốp";
            case "settings": return "Cài đặt";
            default: return id;
        }
    }

    private static View buildTile(final ScreenHost host, final String id) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        String title;
        String sub;
        int iconRes;
        int circleBg;
        int iconTint;
        final View.OnClickListener onClick;

        switch (id) {
            case "maps":
                title = "Maps";
                sub = host.caps.isPackageAvailableForSlot("maps") ? "Mở bản đồ" : "Chưa cài đặt";
                iconRes = R.drawable.ic_map;
                circleBg = pal.primary;
                iconTint = pal.onPrimary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.NAVIGATION); }
                };
                break;
            case "youtube_music":
                title = "YouTube Music";
                sub = host.caps.youtubeMusicInstalled ? "Nghe nhạc · Đã cài" : "Chọn nguồn âm thanh";
                iconRes = R.drawable.ic_play_circle;
                circleBg = pal.audioCircleBg;
                iconTint = pal.audioIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.AUDIO_SOURCES); }
                };
                break;
            case "phone":
                title = "Điện thoại";
                sub = host.caps.hasDialerIntent ? "Gọi rảnh tay" : "Không khả dụng";
                iconRes = R.drawable.ic_phone;
                circleBg = pal.phoneCircleBg;
                iconTint = pal.phoneIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE); }
                };
                break;
            case "bluetooth":
                title = "Bluetooth";
                sub = host.caps.hasBluetoothFeature ? "Mở cài đặt thiết bị" : "Không khả dụng";
                iconRes = R.drawable.ic_bluetooth;
                circleBg = pal.btCircleBg;
                iconTint = pal.btIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.BLUETOOTH); }
                };
                break;
            case "android_auto":
                title = "Android Auto";
                sub = host.caps.androidAutoInstalled ? "Đã cài · Chưa xác minh" : "Chưa cài đặt";
                iconRes = R.drawable.ic_car_front;
                circleBg = pal.dark ? 0xFF1D3B5E : 0xFFD4E5F7;
                iconTint = pal.dark ? 0xFF9AC9FF : 0xFF164D8A;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                };
                break;
            case "apple_carplay":
                title = "Apple CarPlay";
                sub = "Cần phần cứng OEM";
                iconRes = R.drawable.ic_cast;
                circleBg = pal.cardElevated;
                iconTint = pal.textSecondary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                };
                break;
            case "tpms":
                title = "Áp suất lốp";
                sub = "Chỉ đọc · Chưa có dữ liệu";
                iconRes = R.drawable.ic_tpms;
                circleBg = pal.btCircleBg;
                iconTint = pal.primary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.TPMS); }
                };
                break;
            case "settings":
            default:
                title = "Cài đặt";
                sub = "Hệ thống & Giao diện";
                iconRes = R.drawable.ic_settings;
                circleBg = pal.audioCircleBg;
                iconTint = pal.audioIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.SETTINGS); }
                };
                break;
        }

        LinearLayout card = UiFactory.clickableCard(ctx, pal, rm.cardRadiusDp, false, false, onClick);
        int pad = UiFactory.dp(ctx, 20);
        card.setPadding(pad, pad, pad, pad);
        card.setContentDescription(title + " - " + sub);

        card.addView(UiFactory.iconCircle(ctx, iconRes, 56, 27, circleBg, iconTint));
        View spacer = new View(ctx);
        card.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));
        card.addView(UiFactory.singleLine(UiFactory.title(ctx, title, rm.sp(21f), pal.textPrimary, true)));
        card.addView(UiFactory.vSpacer(ctx, 5));
        card.addView(UiFactory.singleLine(UiFactory.body(ctx, sub, rm.sp(13.5f), pal.textSecondary)));
        return card;
    }
}
