package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;

/**
 * Phone Hands-Free (ref: 15-v6.jpg),
 * Phone Connection (ref: 07-v6.jpg), and Connection Help (ref: 16-v6.jpg).
 * Never displays fabricated device names, contact lists or call logs. Wording is for people who are not technical.
 */
public final class PhoneConnectScreen {
    private PhoneConnectScreen() {}

    public static View buildPhone(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        // Top 2 action tabs matching 15-v6.jpg
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.addView(UiFactory.pillButton(ctx, pal, rm, "Mở bàn phím gọi", R.drawable.ic_phone, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchDialer(); }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 56), 1f));
        topBar.addView(UiFactory.hSpacer(ctx, rm.gapDp));
        topBar.addView(UiFactory.pillButton(ctx, pal, rm, "Cài đặt Bluetooth", R.drawable.ic_bluetooth, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.BLUETOOTH); }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 56), 1f));
        root.addView(topBar);
        root.addView(UiFactory.vSpacer(ctx, rm.gapDp));

        // Main privacy-safe center panel
        LinearLayout center = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        center.setGravity(Gravity.CENTER);
        int pad = UiFactory.dp(ctx, 28);
        center.setPadding(pad, pad, pad, pad);
        center.addView(UiFactory.iconCircle(ctx, R.drawable.ic_phone, 68, 32, pal.phoneCircleBg, pal.phoneIconTint));
        center.addView(UiFactory.vSpacer(ctx, 18));
        android.widget.TextView heading = UiFactory.title(ctx, "Gọi điện",
                rm.sp(24f * rm.roomyScale()), pal.textPrimary, true);
        heading.setGravity(Gravity.CENTER);
        center.addView(heading);
        center.addView(UiFactory.vSpacer(ctx, 10));
        String detail = host.caps.hasDialerIntent
                ? "Kết nối điện thoại qua Bluetooth, rồi bấm Mở bàn phím gọi. Danh bạ của bạn không bị đọc."
                : "Xe này chưa gọi điện được. Hãy dùng điện thoại của bạn.";
        android.widget.TextView body = UiFactory.body(ctx, detail, rm.sp(15.5f * rm.roomyScale()), pal.textSecondary);
        body.setGravity(Gravity.CENTER);
        center.addView(body);
        root.addView(center, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(UiFactory.vSpacer(ctx, rm.gapDp));

        // Bottom bar matching 15-v6.jpg
        LinearLayout bottom = UiFactory.card(ctx, pal, 22f, false);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(UiFactory.dp(ctx, 20), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 20), UiFactory.dp(ctx, 14));
        LinearLayout txt = new LinearLayout(ctx);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(UiFactory.title(ctx, "Lái xe an toàn",
                rm.sp(16.5f), pal.textPrimary, true));
        txt.addView(UiFactory.body(ctx,
                "Chỉ bấm số khi xe đã đỗ. Khi đang chạy, dùng nút trên vô lăng.",
                rm.sp(13f), pal.textSecondary));
        bottom.addView(txt, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bottom.addView(UiFactory.hSpacer(ctx, 12));
        bottom.addView(UiFactory.pillButton(ctx, pal, rm, "Trợ giúp", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.CONNECTION_HELP); }
                }));
        root.addView(bottom);
        return root;
    }

    public static View buildPhoneConnection(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        // Android Auto card: opens the separately installed Open Headunit receiver, unnamed in the UI
        final boolean aaInstalled = host.caps.canOpenAndroidAuto();
        LinearLayout aa = projectionCard(host, "Android Auto", "android_auto", R.drawable.ic_car_front,
                CapabilityPolicy.projectionStatus(host.caps.canOpenAndroidAuto()),
                aaInstalled,
                "Dành cho điện thoại Android. Kết nối bằng cáp USB hoặc Wi-Fi.",
                aaInstalled ? "Mở Android Auto" : "Chưa cài đặt",
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchAndroidAuto(); }
                });

        // Apple CarPlay card: opens the separately installed DiPlay receiver
        LinearLayout cp = projectionCard(host, "CarPlay", "carplay", R.drawable.ic_cast,
                CapabilityPolicy.projectionStatus(host.caps.diplayInstalled), host.caps.diplayInstalled,
                "Dành cho iPhone. Kết nối bằng Bluetooth và Wi-Fi.",
                host.caps.diplayInstalled ? "Mở CarPlay" : "Chưa cài đặt",
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchCarPlay(); }
                });

        if (rm.twoPane) {
            topRow.addView(aa, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            topRow.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            topRow.addView(cp, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            root.addView(topRow, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            ScrollView sv = new ScrollView(ctx);
            LinearLayout stack = new LinearLayout(ctx);
            stack.setOrientation(LinearLayout.VERTICAL);
            stack.addView(aa);
            stack.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            stack.addView(cp);
            sv.addView(stack);
            root.addView(sv, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        }

        root.addView(UiFactory.vSpacer(ctx, rm.gapDp));

        // Bottom Bluetooth bar matching 07-v6.jpg
        LinearLayout btBar = UiFactory.card(ctx, pal, 22f, false);
        btBar.setOrientation(LinearLayout.HORIZONTAL);
        btBar.setGravity(Gravity.CENTER_VERTICAL);
        btBar.setPadding(UiFactory.dp(ctx, 20), UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 20), UiFactory.dp(ctx, 16));
        btBar.addView(UiFactory.iconCircle(ctx, R.drawable.ic_bluetooth, 44, 22, pal.btCircleBg, pal.btIconTint));
        btBar.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout btTxt = new LinearLayout(ctx);
        btTxt.setOrientation(LinearLayout.VERTICAL);
        btTxt.addView(UiFactory.title(ctx, "Bluetooth", rm.sp(19f), pal.textPrimary, true));
        btTxt.addView(UiFactory.body(ctx,
                host.caps.bluetoothStatus(),
                rm.sp(13.5f), pal.textSecondary));
        btBar.addView(btTxt, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btBar.addView(UiFactory.pillButton(ctx, pal, rm, "Trợ giúp", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.CONNECTION_HELP); }
                }));
        btBar.addView(UiFactory.hSpacer(ctx, 10));
        btBar.addView(UiFactory.pillButton(ctx, pal, rm, "Chọn điện thoại", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchBluetoothSettings(); }
                }));
        root.addView(btBar);
        return root;
    }

    private static LinearLayout projectionCard(ScreenHost host, String title, String logo, int iconRes, String status,
                                               boolean installed, String info, String cta,
                                               View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, rm.compactHeight ? 16 : 24);
        card.setPadding(pad, pad, pad, pad);

        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        View icon = UiFactory.brandLogo(ctx, logo, 52);
        hdr.addView(icon != null ? icon
                : UiFactory.iconCircle(ctx, iconRes, 52, 26, pal.phoneCircleBg, pal.phoneIconTint));
        hdr.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiFactory.singleLine(UiFactory.title(ctx, title, rm.sp(24f), pal.textPrimary, true)));
        col.addView(UiFactory.singleLine(UiFactory.body(ctx, status, rm.sp(14f),
                installed ? pal.primary : pal.amberText)));
        hdr.addView(col, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(hdr);
        card.addView(UiFactory.vSpacer(ctx, rm.compactHeight ? 8 : 16));
        // Short displays keep the open button on screen; the same guidance lives in Trợ giúp.
        if (rm.compactHeight) {
            card.addView(new Space(ctx), fillHeight());
        } else {
            card.addView(infoBox(host, info), fillHeight());
            card.addView(UiFactory.vSpacer(ctx, 16));
        }
        card.addView(UiFactory.pillButton(ctx, pal, rm, cta, 0, installed, onClick),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        UiFactory.dp(ctx, rm.compactHeight ? 50 : 56)));
        return card;
    }

    public static View buildHelp(final ScreenHost host) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        View c1 = helpCol(host, "Android Auto", R.drawable.ic_car_front,
                CapabilityPolicy.projectionStatus(host.caps.canOpenAndroidAuto()),
                "• Mở khóa điện thoại và bật Bluetooth, Wi-Fi. Nếu dùng dây, hãy thử dây khác.",
                "• Chỉ thử khi xe đã đỗ.",
                "Mở Kết nối", new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                });
        View c2 = helpCol(host, "CarPlay", R.drawable.ic_cast,
                CapabilityPolicy.projectionStatus(host.caps.diplayInstalled),
                "• Mở khóa iPhone và bật Bluetooth, Wi-Fi.",
                "• Nếu iPhone hỏi có dùng CarPlay không, hãy chọn Cho phép.",
                "Quay lại", new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.goBack(); }
                });
        View c3 = helpCol(host, "Bluetooth", R.drawable.ic_bluetooth,
                host.caps.bluetoothStatus(),
                "• Không thấy điện thoại? Tắt Bluetooth rồi bật lại.",
                "• Vẫn chưa được? Xóa tên xe trên điện thoại rồi kết nối lại từ đầu.",
                "Mở Bluetooth", new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchBluetoothSettings(); }
                });

        if (rm.twoPane) {
            row.addView(c1, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            row.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            row.addView(c2, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            row.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            row.addView(c3, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            return row;
        }
        ScrollView sv = new ScrollView(ctx);
        LinearLayout stack = new LinearLayout(ctx);
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.addView(c1);
        stack.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        stack.addView(c2);
        stack.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        stack.addView(c3);
        sv.addView(stack);
        return sv;
    }

    private static View helpCol(ScreenHost host, String title, int iconRes, String status,
                                String tip1, String tip2, String cta, View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 20);
        card.setPadding(pad, pad, pad, pad);

        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(UiFactory.iconCircle(ctx, iconRes, 46, 22, pal.btCircleBg, pal.btIconTint));
        hdr.addView(UiFactory.hSpacer(ctx, 12));
        LinearLayout txt = new LinearLayout(ctx);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(UiFactory.title(ctx, title, rm.sp(20f), pal.textPrimary, true));
        txt.addView(UiFactory.body(ctx, status, rm.sp(12.5f), pal.textSecondary));
        hdr.addView(txt);
        card.addView(hdr);

        card.addView(UiFactory.vSpacer(ctx, 16));
        card.addView(infoBox(host, tip1), tipHeight(rm));
        card.addView(UiFactory.vSpacer(ctx, 10));
        card.addView(infoBox(host, tip2), tipHeight(rm));
        card.addView(UiFactory.vSpacer(ctx, 14));
        card.addView(UiFactory.pillButton(ctx, pal, rm, cta, 0, true, onClick),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 50)));
        return card;
    }

    /** Boxes share the card's free height, so tall displays show larger text instead of a gap. */
    private static LinearLayout.LayoutParams fillHeight() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
    }

    /** Short displays scroll, so tips keep their natural height instead of an equal share that clips the longer one. */
    private static LinearLayout.LayoutParams tipHeight(ResponsiveMetrics rm) {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                rm.compactHeight ? LinearLayout.LayoutParams.WRAP_CONTENT : 0, 1f);
    }

    private static View infoBox(ScreenHost host, String text) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout box = new LinearLayout(ctx);
        box.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 16f));
        box.setPadding(UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 12));
        box.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.TextView tv = UiFactory.body(ctx, text, host.rm.sp(14f * host.rm.roomyScale()), pal.textPrimary);
        tv.setLineSpacing(0f, 1.2f);
        box.addView(tv);
        return box;
    }
}
