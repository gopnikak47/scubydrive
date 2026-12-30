package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.MapPreviewView;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;

/**
 * Navigation hub screen: original urban map preview + official Maps intent + capability-gated real PiP.
 * Never embeds fake live maps, never simulates PiP with an overlay, never blocks OEM camera.
 */
public final class NavigationScreen {
    private NavigationScreen() {}

    /** Explicit size: MATCH_PARENT pills next to a 1px spacer would collapse this column to 1px. */
    private static LinearLayout.LayoutParams wrapContent() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    public static View build(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        // Large original navigation map preview card
        FrameLayout mapFrame = new FrameLayout(ctx);
        mapFrame.addView(new MapPreviewView(ctx, pal, rm),
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

        int inset = UiFactory.dp(ctx, 20);
        LinearLayout topBadges = new LinearLayout(ctx);
        topBadges.setOrientation(LinearLayout.VERTICAL);
        topBadges.addView(UiFactory.statusPill(ctx, "Camera lùi vẫn hoạt động", R.drawable.ic_info,
                pal.dark ? 0xD91A2224 : 0xEBFFFFFF, pal.cardStroke,
                pal.textPrimary, pal.primary, rm.sp(13f), null), wrapContent());
        topBadges.addView(UiFactory.vSpacer(ctx, 8));
        topBadges.addView(UiFactory.statusPill(ctx, "Hình minh họa", 0,
                pal.dark ? 0xCC161B1D : 0xE6FFFFFF, pal.cardStroke,
                pal.textSecondary, pal.textSecondary, rm.sp(12.5f), null), wrapContent());
        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        topLp.setMargins(inset, inset, inset, inset);
        mapFrame.addView(topBadges, topLp);

        LinearLayout botRow = new LinearLayout(ctx);
        botRow.setOrientation(LinearLayout.HORIZONTAL);
        botRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.addView(UiFactory.title(ctx, "Bản đồ & Dẫn đường", rm.sp(25f), pal.textPrimary, true));
        titleCol.addView(UiFactory.vSpacer(ctx, 4));
        String mapStatus = host.caps.mapsInstalled
                ? "Google Maps"
                : (host.caps.hasGeoIntent ? "Có ứng dụng bản đồ" : "Chưa cài ứng dụng bản đồ");
        titleCol.addView(UiFactory.body(ctx, mapStatus, rm.sp(14f), pal.textSecondary));
        botRow.addView(titleCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        botRow.addView(UiFactory.pillButton(ctx, pal, rm, "Mở bản đồ", R.drawable.ic_nav, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchMaps(); }
                }));
        FrameLayout.LayoutParams botLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        botLp.setMargins(inset, inset, inset, inset);
        mapFrame.addView(botRow, botLp);

        if (rm.twoPane) {
            root.addView(mapFrame, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.45f));
            root.addView(UiFactory.hSpacer(ctx, rm.gapDp));
        } else {
            root.addView(mapFrame, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 250)));
            root.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        }

        // Right capability panel: PiP + Camera Safety + Back
        LinearLayout panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);

        LinearLayout pipCard = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 20);
        pipCard.setPadding(pad, pad, pad, pad);
        LinearLayout pipHdr = new LinearLayout(ctx);
        pipHdr.setOrientation(LinearLayout.HORIZONTAL);
        pipHdr.setGravity(Gravity.CENTER_VERTICAL);
        pipHdr.addView(UiFactory.iconCircle(ctx, R.drawable.ic_pip, 46, 22, pal.btCircleBg, pal.btIconTint));
        pipHdr.addView(UiFactory.hSpacer(ctx, 12));
        LinearLayout pipCol = new LinearLayout(ctx);
        pipCol.setOrientation(LinearLayout.VERTICAL);
        pipCol.addView(UiFactory.title(ctx, "Thu nhỏ màn hình", rm.sp(19f), pal.textPrimary, true));
        pipCol.addView(UiFactory.vSpacer(ctx, 3));
        String pipLabel = CapabilityPolicy.pipStatusLabel(Build.VERSION.SDK_INT, host.caps.hasPipFeature);
        pipCol.addView(UiFactory.body(ctx, pipLabel, rm.sp(13.5f),
                host.caps.isSystemPipSupported ? pal.primary : pal.amberText));
        pipHdr.addView(pipCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        pipCard.addView(pipHdr);
        pipCard.addView(UiFactory.vSpacer(ctx, 14));
        pipCard.addView(UiFactory.body(ctx,
                "Thu ScubyDrive thành ô nhỏ ở góc, để vừa xem giờ vừa dùng ứng dụng khác.",
                rm.sp(13.5f), pal.textSecondary));
        pipCard.addView(UiFactory.vSpacer(ctx, 16));
        if (host.caps.isSystemPipSupported) {
            pipCard.addView(UiFactory.pillButton(ctx, pal, rm, "Thu nhỏ", R.drawable.ic_pip, false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.requestPip(); }
                    }));
        } else {
            pipCard.addView(UiFactory.statusPill(ctx, "Xe này không có tính năng này", 0,
                    pal.amberBg, pal.amberStroke, pal.amberText, pal.amberText, rm.sp(13f), null));
        }
        panel.addView(pipCard);

        panel.addView(UiFactory.vSpacer(ctx, rm.gapDp));

        LinearLayout safeCard = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        safeCard.setPadding(pad, pad, pad, pad);
        safeCard.addView(UiFactory.title(ctx, "Lái xe an toàn", rm.sp(18f), pal.textPrimary, true));
        safeCard.addView(UiFactory.vSpacer(ctx, 8));
        safeCard.addView(UiFactory.body(ctx,
                "• Đặt điểm đến trước khi chạy.\n• Chỉ chạm màn hình khi xe đã đỗ.",
                rm.sp(13.5f), pal.textSecondary));
        panel.addView(safeCard);

        View flex = new View(ctx);
        panel.addView(flex, new LinearLayout.LayoutParams(1, 0, 1f));

        panel.addView(UiFactory.pillButton(ctx, pal, rm, "Quay lại Trang chủ", R.drawable.ic_back, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.goBack(); }
                }));

        if (rm.twoPane) {
            root.addView(panel, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.95f));
        } else {
            root.addView(panel);
        }
        return root;
    }
}
