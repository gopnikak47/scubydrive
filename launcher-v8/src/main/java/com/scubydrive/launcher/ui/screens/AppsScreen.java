package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.CapabilityPolicy;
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
                    : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 135));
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
            case "maps": return "Google Maps";
            case "vietmap": return "Vietmap Live";
            case "youtube": return "YouTube";
            case "stock_launcher": return "Màn hình gốc";
            case "youtube_music": return "YouTube Music";
            case "phone": return "Điện thoại";
            case "bluetooth": return "Bluetooth";
            case "android_auto": return "Android Auto";
            case "apple_carplay": return "CarPlay";
            case "tpms": return "Áp suất lốp";
            case "camera_360": return "Camera 360";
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
                title = "Google Maps";
                sub = host.caps.isPackageAvailableForSlot("maps") ? "Mở bản đồ" : "Chưa cài đặt";
                iconRes = R.drawable.ic_map;
                circleBg = pal.primary;
                iconTint = pal.onPrimary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.NAVIGATION); }
                };
                break;
            case "vietmap":
                title = "Vietmap Live";
                sub = host.caps.vietmapInstalled ? "Dẫn đường" : "Chưa cài đặt";
                iconRes = R.drawable.ic_nav;
                circleBg = pal.primary;
                iconTint = pal.onPrimary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchVietmap(); }
                };
                break;
            case "youtube_music":
                title = "YouTube Music";
                sub = host.caps.youtubeMusicInstalled ? "Nghe nhạc" : "Chọn nơi nghe nhạc";
                iconRes = R.drawable.ic_play_circle;
                circleBg = pal.audioCircleBg;
                iconTint = pal.audioIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.AUDIO_SOURCES); }
                };
                break;
            case "youtube":
                title = "YouTube";
                sub = host.caps.youtubeInstalled ? "Chỉ xem khi đỗ xe" : "Chưa cài đặt";
                iconRes = R.drawable.ic_play;
                circleBg = 0xFFC4302B;
                iconTint = 0xFFFFFFFF;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchYouTube(); }
                };
                break;
            case "stock_launcher":
                title = "Màn hình gốc";
                sub = "Tất cả ứng dụng của xe";
                iconRes = R.drawable.ic_apps;
                circleBg = pal.cardElevated;
                iconTint = pal.textSecondary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchStockLauncher(); }
                };
                break;
            case "phone":
                title = "Điện thoại";
                sub = host.caps.hasDialerIntent ? "Gọi điện" : "Chưa dùng được";
                iconRes = R.drawable.ic_phone;
                circleBg = pal.phoneCircleBg;
                iconTint = pal.phoneIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE); }
                };
                break;
            case "bluetooth":
                title = "Bluetooth";
                sub = host.caps.hasBluetoothFeature ? "Kết nối điện thoại" : "Chưa dùng được";
                iconRes = R.drawable.ic_bluetooth;
                circleBg = pal.btCircleBg;
                iconTint = pal.btIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.BLUETOOTH); }
                };
                break;
            case "android_auto":
                title = "Android Auto";
                sub = host.caps.canOpenAndroidAuto() ? "" : "Chưa cài đặt";
                iconRes = R.drawable.ic_car_front;
                circleBg = pal.dark ? 0xFF1D3B5E : 0xFFD4E5F7;
                iconTint = pal.dark ? 0xFF9AC9FF : 0xFF164D8A;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchAndroidAuto(); }
                };
                break;
            case "apple_carplay":
                title = "CarPlay";
                sub = host.caps.diplayInstalled ? "" : "Chưa cài đặt";
                iconRes = R.drawable.ic_cast;
                circleBg = pal.cardElevated;
                iconTint = pal.textSecondary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchCarPlay(); }
                };
                break;
            case "camera_360":
                title = "Camera 360";
                sub = host.caps.camera360Installed ? "Xem quanh xe" : "Xe không có";
                iconRes = R.drawable.ic_camera;
                circleBg = pal.btCircleBg;
                iconTint = pal.primary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchCamera360(); }
                };
                break;
            case "tpms":
                title = "Áp suất lốp";
                sub = CapabilityPolicy.tpmsStatusShort(host.caps.tpmsAppInstalled);
                iconRes = R.drawable.ic_tpms;
                circleBg = pal.btCircleBg;
                iconTint = pal.primary;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.openTpms(); }
                };
                break;
            case "settings":
            default:
                title = "Cài đặt";
                sub = "Chữ, màu, hình nền";
                iconRes = R.drawable.ic_settings;
                circleBg = pal.audioCircleBg;
                iconTint = pal.audioIconTint;
                onClick = new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.SETTINGS); }
                };
                break;
        }

        LinearLayout card = UiFactory.clickableCard(ctx, pal, rm.cardRadiusDp, false, false, onClick);
        int pad = UiFactory.dp(ctx, rm.compactHeight ? 12 : 20);
        card.setPadding(pad, pad, pad, pad);
        card.setContentDescription(sub.isEmpty() ? title : title + " - " + sub);

        String logoName = "android_auto".equals(id) ? id : "apple_carplay".equals(id) ? "carplay" : null;
        View logo = logoName == null ? null : UiFactory.brandLogo(ctx, logoName, rm.compactHeight ? 48 : 56);
        card.addView(logo != null ? logo : UiFactory.iconCircle(ctx, iconRes, rm.compactHeight ? 48 : 56, rm.compactHeight ? 24 : 27, circleBg, iconTint));
        View spacer = new View(ctx);
        card.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));
        card.addView(UiFactory.singleLine(UiFactory.title(ctx, title, rm.sp(rm.compactHeight ? 18.5f : 21f), pal.textPrimary, true)));
        card.addView(UiFactory.vSpacer(ctx, 5));
        card.addView(UiFactory.singleLine(UiFactory.body(ctx, sub, rm.sp(13.5f), pal.textSecondary)));
        return card;
    }
}
