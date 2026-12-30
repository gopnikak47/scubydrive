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

/**
 * Phone Hands-Free (ref: 15-v6.jpg), Bluetooth (ref: 11-v6.jpg),
 * Phone Connection (ref: 07-v6.jpg), and Connection Help (ref: 16-v6.jpg).
 * Never displays fabricated device names, contact lists, call logs, or HFP claims.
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
        topBar.addView(UiFactory.pillButton(ctx, pal, rm, "Mở Điện thoại (Quay số)", R.drawable.ic_phone, true,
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
        center.addView(UiFactory.title(ctx, "Không đọc danh bạ hoặc lịch sử cuộc gọi",
                rm.sp(24f), pal.textPrimary, true));
        center.addView(UiFactory.vSpacer(ctx, 10));
        String detail = host.caps.hasDialerIntent
                ? "ScubyDrive chỉ mở ứng dụng Điện thoại gốc qua intent chuẩn ACTION_DIAL. Không yêu cầu quyền gọi điện hoặc đọc danh bạ."
                : "Thiết bị này không cung cấp ứng dụng Điện thoại chuẩn để mở quay số.";
        android.widget.TextView body = UiFactory.body(ctx, detail, rm.sp(15.5f), pal.textSecondary);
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
        txt.addView(UiFactory.title(ctx, "Bluetooth rảnh tay · Chưa xác minh HFP",
                rm.sp(16.5f), pal.textPrimary, true));
        txt.addView(UiFactory.body(ctx,
                "Chỉ thao tác quay số khi xe đang đỗ an toàn. Dùng nút vô lăng hoặc ứng dụng OEM.",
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

    public static View buildBluetooth(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        // Left primary card matching 11-v6.jpg
        LinearLayout left = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 24);
        left.setPadding(pad, pad, pad, pad);

        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(UiFactory.iconCircle(ctx, R.drawable.ic_bluetooth, 56, 26, pal.btCircleBg, pal.btIconTint));
        hdr.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout hcol = new LinearLayout(ctx);
        hcol.setOrientation(LinearLayout.VERTICAL);
        hcol.addView(UiFactory.title(ctx, "Bluetooth hệ thống", rm.sp(24f), pal.textPrimary, true));
        hcol.addView(UiFactory.vSpacer(ctx, 4));
        String shortState = CapabilityPolicy.bluetoothStatusShort(
                host.caps.hasBluetoothFeature, host.caps.hasBluetoothSettingsIntent);
        hcol.addView(UiFactory.body(ctx, shortState, rm.sp(15f),
                host.caps.hasBluetoothFeature ? pal.primary : pal.amberText));
        hdr.addView(hcol, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        left.addView(hdr);

        left.addView(UiFactory.vSpacer(ctx, 18));
        LinearLayout notice = new LinearLayout(ctx);
        notice.setOrientation(LinearLayout.VERTICAL);
        notice.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 18f));
        notice.setPadding(UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 14));
        notice.addView(UiFactory.body(ctx,
                CapabilityPolicy.bluetoothStatusDetail(host.caps.hasBluetoothFeature, host.caps.hasBluetoothSettingsIntent),
                rm.sp(14.5f), pal.textSecondary));
        left.addView(notice);

        left.addView(new View(ctx), new LinearLayout.LayoutParams(1, 0, 1f));
        left.addView(UiFactory.vSpacer(ctx, 16));

        left.addView(UiFactory.pillButton(ctx, pal, rm, "Mở Cài đặt Bluetooth", R.drawable.ic_bluetooth, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchBluetoothSettings(); }
                }), new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 58)));

        left.addView(UiFactory.vSpacer(ctx, 12));
        LinearLayout subRow = new LinearLayout(ctx);
        subRow.setOrientation(LinearLayout.HORIZONTAL);
        subRow.addView(UiFactory.pillButton(ctx, pal, rm, "Mở Điện thoại", R.drawable.ic_phone, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchDialer(); }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 52), 1f));
        subRow.addView(UiFactory.hSpacer(ctx, 10));
        subRow.addView(UiFactory.pillButton(ctx, pal, rm, "Kết nối điện thoại", R.drawable.ic_cast, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 52), 1f));
        left.addView(subRow);

        if (rm.twoPane) {
            root.addView(left, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.25f));
            root.addView(UiFactory.hSpacer(ctx, rm.gapDp));
        } else {
            root.addView(left);
            root.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        }

        // Right column: truthful HFP & privacy info + troubleshooting card
        LinearLayout right = new LinearLayout(ctx);
        right.setOrientation(LinearLayout.VERTICAL);

        LinearLayout privacyCard = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        privacyCard.setPadding(pad, pad, pad, pad);
        privacyCard.addView(UiFactory.title(ctx, "Quyền riêng tư & HFP", rm.sp(21f), pal.textPrimary, true));
        privacyCard.addView(UiFactory.vSpacer(ctx, 12));
        privacyCard.addView(UiFactory.body(ctx,
                "• Không quét hoặc liệt kê tên điện thoại đã ghép nối.\n• Không tự tạo Bluetooth stack thay thế OEM.\n• Không giữ ứng dụng OEM chạy nền hoặc xin quyền hệ thống.",
                rm.sp(14.5f), pal.textSecondary));
        privacyCard.addView(UiFactory.vSpacer(ctx, 16));
        privacyCard.addView(UiFactory.statusPill(ctx, "Trạng thái HFP nền: Chưa xác minh", 0,
                pal.amberBg, pal.amberStroke, pal.amberText, pal.amberText, rm.sp(13f), null));
        right.addView(privacyCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        right.addView(UiFactory.vSpacer(ctx, rm.gapDp));

        LinearLayout helpCard = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        helpCard.setOrientation(LinearLayout.HORIZONTAL);
        helpCard.setGravity(Gravity.CENTER_VERTICAL);
        helpCard.setPadding(UiFactory.dp(ctx, 20), UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 20), UiFactory.dp(ctx, 18));
        LinearLayout hTxt = new LinearLayout(ctx);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        hTxt.addView(UiFactory.title(ctx, "Gặp sự cố kết nối?", rm.sp(18f), pal.textPrimary, true));
        hTxt.addView(UiFactory.body(ctx, "Xem hướng dẫn Bluetooth & Rảnh tay", rm.sp(13.5f), pal.textSecondary));
        helpCard.addView(hTxt, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        helpCard.addView(UiFactory.pillButton(ctx, pal, rm, "Trợ giúp", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.CONNECTION_HELP); }
                }));
        right.addView(helpCard);

        root.addView(right, rm.twoPane
                ? UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f)
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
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

        // Android Auto card
        LinearLayout aa = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 24);
        aa.setPadding(pad, pad, pad, pad);
        LinearLayout aaHdr = new LinearLayout(ctx);
        aaHdr.setOrientation(LinearLayout.HORIZONTAL);
        aaHdr.setGravity(Gravity.CENTER_VERTICAL);
        aaHdr.addView(UiFactory.iconCircle(ctx, R.drawable.ic_car_front, 52, 26,
                pal.phoneCircleBg, pal.phoneIconTint));
        aaHdr.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout aaCol = new LinearLayout(ctx);
        aaCol.setOrientation(LinearLayout.VERTICAL);
        aaCol.addView(UiFactory.title(ctx, "Android Auto", rm.sp(24f), pal.textPrimary, true));
        aaCol.addView(UiFactory.body(ctx, CapabilityPolicy.androidAutoStatus(host.caps.androidAutoInstalled),
                rm.sp(14f), host.caps.androidAutoInstalled ? pal.primary : pal.textMuted));
        aaHdr.addView(aaCol);
        aa.addView(aaHdr);
        aa.addView(new View(ctx), new LinearLayout.LayoutParams(1, 0, 1f));
        aa.addView(UiFactory.vSpacer(ctx, 14));
        aa.addView(UiFactory.body(ctx,
                "Chỉ mở gói Android Auto chính thức khi đã cài đặt. Phản chiếu màn hình phụ thuộc phần cứng & cáp USB/Wi-Fi.",
                rm.sp(14f), pal.textSecondary));
        aa.addView(UiFactory.vSpacer(ctx, 16));
        aa.addView(UiFactory.pillButton(ctx, pal, rm,
                host.caps.androidAutoInstalled ? "Mở Android Auto" : "Chưa cài Android Auto",
                0, host.caps.androidAutoInstalled,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchAndroidAuto(); }
                }), new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 56)));

        // Apple CarPlay card
        LinearLayout cp = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        cp.setPadding(pad, pad, pad, pad);
        LinearLayout cpHdr = new LinearLayout(ctx);
        cpHdr.setOrientation(LinearLayout.HORIZONTAL);
        cpHdr.setGravity(Gravity.CENTER_VERTICAL);
        cpHdr.addView(UiFactory.iconCircle(ctx, R.drawable.ic_cast, 52, 26,
                pal.cardElevated, pal.textSecondary));
        cpHdr.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout cpCol = new LinearLayout(ctx);
        cpCol.setOrientation(LinearLayout.VERTICAL);
        cpCol.addView(UiFactory.title(ctx, "Apple CarPlay", rm.sp(24f), pal.textPrimary, true));
        cpCol.addView(UiFactory.body(ctx, CapabilityPolicy.carPlayStatus(),
                rm.sp(14f), pal.amberText));
        cpHdr.addView(cpCol);
        cp.addView(cpHdr);
        cp.addView(new View(ctx), new LinearLayout.LayoutParams(1, 0, 1f));
        cp.addView(UiFactory.vSpacer(ctx, 14));
        cp.addView(UiFactory.body(ctx,
                "CarPlay không có API công khai cho launcher Android độc lập. Sử dụng ứng dụng/adapter OEM được nhà sản xuất hỗ trợ.",
                rm.sp(14f), pal.textSecondary));
        cp.addView(UiFactory.vSpacer(ctx, 16));
        cp.addView(UiFactory.statusPill(ctx, "Cần ứng dụng / phần cứng OEM", 0,
                pal.amberBg, pal.amberStroke, pal.amberText, pal.amberText, rm.sp(13.5f), null));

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
        btTxt.addView(UiFactory.title(ctx, "Bluetooth Rảnh tay", rm.sp(19f), pal.textPrimary, true));
        btTxt.addView(UiFactory.body(ctx,
                CapabilityPolicy.bluetoothStatusShort(host.caps.hasBluetoothFeature, host.caps.hasBluetoothSettingsIntent),
                rm.sp(13.5f), pal.textSecondary));
        btBar.addView(btTxt, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btBar.addView(UiFactory.pillButton(ctx, pal, rm, "Trợ giúp", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.CONNECTION_HELP); }
                }));
        btBar.addView(UiFactory.hSpacer(ctx, 10));
        btBar.addView(UiFactory.pillButton(ctx, pal, rm, "Quản lý Bluetooth", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchBluetoothSettings(); }
                }));
        root.addView(btBar);
        return root;
    }

    public static View buildHelp(final ScreenHost host) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        View c1 = helpCol(host, "Android Auto", R.drawable.ic_car_front,
                host.caps.androidAutoInstalled ? "Đã cài đặt · Chưa xác minh" : "Chưa cài đặt",
                "• Kiểm tra cáp USB truyền dữ liệu hoặc Wi-Fi tương thích trên điện thoại.",
                "• Chỉ kiểm tra kết nối khi xe đang đỗ an toàn.",
                "Mở Kết nối", new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                });
        View c2 = helpCol(host, "Apple CarPlay", R.drawable.ic_cast,
                "Cần phần cứng OEM",
                "• CarPlay không chạy trực tiếp qua launcher Android độc lập.",
                "• Liên hệ nhà cung cấp đầu xe để kiểm tra ứng dụng OEM hỗ trợ.",
                "Quay lại", new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.goBack(); }
                });
        View c3 = helpCol(host, "Bluetooth", R.drawable.ic_bluetooth,
                CapabilityPolicy.bluetoothStatusShort(host.caps.hasBluetoothFeature, host.caps.hasBluetoothSettingsIntent),
                "• Tắt rồi bật lại Bluetooth trên điện thoại và màn hình nếu không thấy thiết bị.",
                "• Trạng thái HFP khi thoát ứng dụng OEM cần kiểm tra thực tế khi đỗ xe.",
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
        card.addView(tipBox(host, tip1));
        card.addView(UiFactory.vSpacer(ctx, 10));
        card.addView(tipBox(host, tip2));
        card.addView(new View(ctx), new LinearLayout.LayoutParams(1, 0, 1f));
        card.addView(UiFactory.vSpacer(ctx, 14));
        card.addView(UiFactory.pillButton(ctx, pal, rm, cta, 0, true, onClick),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 50)));
        return card;
    }

    private static View tipBox(ScreenHost host, String text) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout box = new LinearLayout(ctx);
        box.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 16f));
        box.setPadding(UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 12));
        box.addView(UiFactory.body(ctx, text, host.rm.sp(13.5f), pal.textPrimary));
        return box;
    }
}
