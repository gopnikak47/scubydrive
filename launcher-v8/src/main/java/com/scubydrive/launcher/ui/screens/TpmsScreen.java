package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;
import com.scubydrive.launcher.ui.WallpaperLoader;

/**
 * Read-only TPMS screen matching ScubyDrive V6 layout (ref: 10-v6.jpg).
 * Never invents tire pressure or sensor temperatures without a verified public source.
 */
public final class TpmsScreen {
    private TpmsScreen() {}

    public static View build(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        CapabilityPolicy.TpmsSnapshot tpms = host.tpms;

        LinearLayout outer = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 20);
        outer.setPadding(pad, pad, pad, pad);

        LinearLayout middle = new LinearLayout(ctx);
        middle.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        middle.setGravity(Gravity.CENTER);

        // Left wheel column
        LinearLayout leftCol = new LinearLayout(ctx);
        leftCol.setOrientation(rm.twoPane ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        addWheelPair(ctx, rm, leftCol,
                wheelCard(host, "Trước trái", tpms.frontLeft, tpms.statusLabel),
                wheelCard(host, "Sau trái", tpms.rearLeft, tpms.statusLabel));

        // Center silver sedan card matching 10-v6.jpg
        FrameLayout carCard = new FrameLayout(ctx);
        carCard.setBackground(UiFactory.roundRect(ctx, pal.carMatteBg, pal.cardStroke, 1f, 22f));
        carCard.setClipToOutline(true);
        ImageView carIv = UiFactory.backdropImage(ctx);
        WallpaperLoader.loadDrawableAsync(ctx, carIv, R.drawable.car_top_silhouette, 320);
        carIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int carPad = UiFactory.dp(ctx, 10);
        carIv.setPadding(carPad, carPad, carPad, carPad);
        carCard.addView(carIv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Right wheel column
        LinearLayout rightCol = new LinearLayout(ctx);
        rightCol.setOrientation(rm.twoPane ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        addWheelPair(ctx, rm, rightCol,
                wheelCard(host, "Trước phải", tpms.frontRight, tpms.statusLabel),
                wheelCard(host, "Sau phải", tpms.rearRight, tpms.statusLabel));

        if (rm.twoPane) {
            middle.addView(leftCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            middle.addView(UiFactory.hSpacer(ctx, 18));
            middle.addView(carCard, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.92f));
            middle.addView(UiFactory.hSpacer(ctx, 18));
            middle.addView(rightCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            outer.addView(middle, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            outer.addView(leftCol, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 120)));
            outer.addView(UiFactory.vSpacer(ctx, 12));
            outer.addView(carCard, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            outer.addView(UiFactory.vSpacer(ctx, 12));
            outer.addView(rightCol, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 120)));
        }

        outer.addView(UiFactory.vSpacer(ctx, 16));

        // Bottom notice bar matching 10-v6.jpg
        LinearLayout footer = new LinearLayout(ctx);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 18f));
        footer.setPadding(UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 12));
        footer.addView(UiFactory.body(ctx,
                tpms.available ? "Hiển thị chỉ đọc · Số liệu lấy từ ứng dụng TPMS"
                        : "Hiển thị chỉ đọc · Chưa nhận được số liệu từ ứng dụng TPMS",
                rm.sp(14f), pal.textSecondary),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        footer.addView(UiFactory.pillButton(ctx, pal, rm, "Quay lại", R.drawable.ic_back, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.goBack(); }
                }));
        outer.addView(footer);
        return outer;
    }

    private static void addWheelPair(Context ctx, ResponsiveMetrics rm, LinearLayout parent,
                                     View a, View b) {
        if (rm.twoPane) {
            parent.addView(a, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            parent.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            parent.addView(b, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            parent.addView(a, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            parent.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            parent.addView(b, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        }
    }

    private static View wheelCard(ScreenHost host, String label, String value, String status) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 20f));
        boolean tight = rm.compactHeight || !rm.twoPane;
        int padV = UiFactory.dp(ctx, tight ? 8 : 16);
        card.setPadding(UiFactory.dp(ctx, 18), padV, UiFactory.dp(ctx, 18), padV);
        card.addView(UiFactory.title(ctx, label, rm.sp(17f), pal.textSecondary, false));
        card.addView(UiFactory.vSpacer(ctx, tight ? 4 : 14));
        card.addView(UiFactory.title(ctx, value, rm.sp(tight ? 28f : 38f), pal.textPrimary, true));
        card.addView(UiFactory.vSpacer(ctx, tight ? 4 : 12));
        card.addView(UiFactory.body(ctx, status, rm.sp(13.5f), pal.textMuted));
        return card;
    }
}
