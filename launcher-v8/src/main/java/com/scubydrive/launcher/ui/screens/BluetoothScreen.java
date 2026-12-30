package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.platform.BluetoothDevices;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;

import java.util.List;

/** Paired devices, search and pairing, laid out as one scrolling list like ordinary Bluetooth settings. */
public final class BluetoothScreen {
    public interface Actions {
        void turnOn();
        void search();
        void add(BluetoothDevices.Item item);
        void connect(BluetoothDevices.Item item);
        void forget(BluetoothDevices.Item item);
    }

    private BluetoothScreen() {}

    public static View build(final ScreenHost host, BluetoothDevices devices, final Actions actions) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        boolean on = devices.isOn();
        boolean searching = devices.isSearching();
        String name = devices.carName();
        String detail = !devices.exists() ? "Xe này không có Bluetooth"
                : !on ? "Đang tắt" : name.isEmpty() ? "Đang bật" : "Tên xe này: " + name;
        View action = !devices.exists() ? null : on
                ? button(host, searching ? "Đang tìm…" : "Thêm thiết bị", true, new View.OnClickListener() {
                    @Override public void onClick(View v) { actions.search(); }
                })
                : button(host, "Bật Bluetooth", true, new View.OnClickListener() {
                    @Override public void onClick(View v) { actions.turnOn(); }
                });
        root.addView(row(host, R.drawable.ic_bluetooth, "Bluetooth", detail, false, action));

        if (on) {
            List<BluetoothDevices.Item> nearby = devices.nearby();
            if (searching || !nearby.isEmpty()) {
                root.addView(heading(host, "Thiết bị ở gần"));
                if (nearby.isEmpty()) root.addView(note(host, "Đang tìm. Hãy mở Bluetooth trên điện thoại và để màn hình sáng."));
                for (final BluetoothDevices.Item item : nearby) {
                    root.addView(row(host, icon(item), item.name, item.pairing ? "Đang thêm… Bấm đồng ý nếu được hỏi" : "Chưa thêm", false,
                            item.pairing ? null : button(host, "Thêm", true, new View.OnClickListener() {
                                @Override public void onClick(View v) { actions.add(item); }
                            })));
                    root.addView(UiFactory.vSpacer(ctx, 10));
                }
            }
            root.addView(heading(host, "Thiết bị đã thêm"));
            List<BluetoothDevices.Item> paired = devices.paired();
            if (paired.isEmpty()) root.addView(note(host, "Chưa có thiết bị nào. Bấm Thêm thiết bị để bắt đầu."));
            for (final BluetoothDevices.Item item : paired) {
                View forget = button(host, "Xóa", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { actions.forget(item); }
                });
                View connect = item.connected ? null : button(host, "Kết nối", true, new View.OnClickListener() {
                    @Override public void onClick(View v) { actions.connect(item); }
                });
                root.addView(row(host, icon(item), item.name, item.connected ? "Đang kết nối" : "Chưa kết nối", item.connected,
                        connect, forget));
                root.addView(UiFactory.vSpacer(ctx, 10));
            }
            root.addView(note(host, name.isEmpty()
                    ? "Không thấy điện thoại? Mở Bluetooth trên điện thoại rồi chọn tên xe ở đó."
                    : "Không thấy điện thoại? Mở Bluetooth trên điện thoại rồi chọn “" + name + "”."));
        }
        root.addView(UiFactory.vSpacer(ctx, 10));
        root.addView(row(host, R.drawable.ic_settings, "Cài đặt Bluetooth của xe", "Mở khi cách trên chưa được", false,
                button(host, "Mở", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchBluetoothSettings(); }
                })));
        return root;
    }

    private static int icon(BluetoothDevices.Item item) {
        return item.phone ? R.drawable.ic_phone : R.drawable.ic_bluetooth;
    }

    /** Text takes what the buttons leave and is cut with an ellipsis, so buttons never touch or shrink. */
    private static View row(ScreenHost host, int iconRes, String title, String detail, boolean active, View... buttons) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout row = UiFactory.card(ctx, pal, 20f, false);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int padH = UiFactory.dp(ctx, 16);
        int padV = UiFactory.dp(ctx, 10);
        row.setPadding(padH, padV, padH, padV);
        row.addView(UiFactory.iconCircle(ctx, iconRes, 44, 22, pal.btCircleBg, pal.btIconTint));
        row.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout text = new LinearLayout(ctx);
        text.setOrientation(LinearLayout.VERTICAL);
        text.addView(UiFactory.singleLine(UiFactory.title(ctx, title, rm.sp(19f), pal.textPrimary, true)));
        text.addView(UiFactory.singleLine(UiFactory.body(ctx, detail, rm.sp(14.5f),
                active ? pal.primary : pal.textSecondary)));
        row.addView(text, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        for (View button : buttons) {
            if (button == null) continue;
            row.addView(UiFactory.hSpacer(ctx, 12));
            row.addView(button);
        }
        return row;
    }

    private static View button(ScreenHost host, String label, boolean primary, View.OnClickListener onClick) {
        return UiFactory.pillButton(host.context, host.pal, host.rm, label, 0, primary, onClick);
    }

    private static View heading(ScreenHost host, String text) {
        View view = UiFactory.title(host.context, text, host.rm.sp(17f), host.pal.textPrimary, true);
        int side = UiFactory.dp(host.context, 6);
        view.setPadding(side, UiFactory.dp(host.context, 16), side, UiFactory.dp(host.context, 8));
        return view;
    }

    private static View note(ScreenHost host, String text) {
        View view = UiFactory.body(host.context, text, host.rm.sp(15f), host.pal.textPrimary);
        int side = UiFactory.dp(host.context, 6);
        view.setPadding(side, UiFactory.dp(host.context, 4), side, UiFactory.dp(host.context, 6));
        return view;
    }
}
