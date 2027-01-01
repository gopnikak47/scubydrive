package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.MapPreviewView;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;
import com.scubydrive.launcher.ui.WallpaperLoader;

/**
 * Native V8 Home screen faithfully matching ScubyDrive V6 visual hierarchy:
 * - NAVIGATION preset (ref: 01-v6.jpg): 58% map card left + stacked audio/phone cards right
 * - MEDIA preset (ref: 02-v6.jpg): 58% large audio card left + compact map/phone cards right
 * - MINIMAL preset (ref: 03-v6.jpg): calm clock card left + 3 large horizontal shortcut tiles right
 * - Bottom compact 3-card status strip: Bluetooth, Projection, TPMS (truthful states only).
 */
public final class HomeScreen {
    public static final String TAG_TPMS_CARD = "tpms_card";

    private HomeScreen() {}

    public static View build(final ScreenHost host, String clockText, String dateText) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;
        LauncherState state = host.state;

        if (!rm.twoPane) {
            return buildCompactScrollable(host, clockText, dateText);
        }

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout mainRow = new LinearLayout(ctx);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mainLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        mainRow.setLayoutParams(mainLp);

        if (state.homePreset == LauncherState.HomePreset.MEDIA) {
            mainRow.addView(buildMediaCard(host, true), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.38f));
            mainRow.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            LinearLayout right = new LinearLayout(ctx);
            right.setOrientation(LinearLayout.VERTICAL);
            right.addView(buildMapCard(host, true), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, rm.compactHeight ? 1.60f : 1.05f));
            right.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            right.addView(buildPhoneCard(host, false), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, rm.compactHeight ? 1.00f : 0.95f));
            mainRow.addView(right, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        } else if (state.homePreset == LauncherState.HomePreset.MINIMAL) {
            mainRow.addView(buildClockCard(host, clockText, dateText),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.96f));
            mainRow.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            LinearLayout right = new LinearLayout(ctx);
            right.setOrientation(LinearLayout.VERTICAL);
            right.addView(buildMinimalRow(host, "Bản đồ",
                    host.caps.isPackageAvailableForSlot("maps") ? "Mở bản đồ" : "Chưa cài ứng dụng bản đồ",
                    R.drawable.ic_nav, host.pal.primary, host.pal.onPrimary,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.NAVIGATION); }
                    }),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            right.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            right.addView(buildMinimalRow(host, "Âm thanh", audioSourceLabel(state.preferredAudioId) + " · Chạm để mở",
                    R.drawable.ic_headphones, host.pal.audioCircleBg, host.pal.audioIconTint,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.AUDIO_PLAYER); }
                    }),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            right.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            right.addView(buildMinimalRow(host, "Điện thoại",
                    host.caps.hasDialerIntent ? "Mở bàn phím gọi" : "Chưa gọi được trên xe này",
                    R.drawable.ic_phone, host.pal.phoneCircleBg, host.pal.phoneIconTint,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE); }
                    }),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            mainRow.addView(right, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.38f));
        } else {
            // Default NAVIGATION preset matching 01-v6.jpg (57.2% : 40.4%)
            mainRow.addView(buildMapCard(host, false),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.40f));
            mainRow.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            LinearLayout right = new LinearLayout(ctx);
            right.setOrientation(LinearLayout.VERTICAL);
            // Short displays: start from each card's natural height so a fixed ratio cannot clip the media keys.
            int cardH = rm.compactHeight ? LinearLayout.LayoutParams.WRAP_CONTENT : 0;
            right.addView(buildMediaCard(host, false), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, cardH, rm.compactHeight ? 1.00f : 2.10f));
            right.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            right.addView(buildPhoneCard(host, false), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, cardH, 1.00f));
            mainRow.addView(right, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        }

        root.addView(mainRow);

        if (state.showStatusStrip) {
            root.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            root.addView(buildBottomStatusStrip(host));
        }
        return root;
    }

    private static View buildCompactScrollable(ScreenHost host, String clockText, String dateText) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;
        ScrollView sv = new ScrollView(ctx);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        View mapCard = buildMapCard(host, true);
        col.addView(mapCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 210)));
        col.addView(UiFactory.vSpacer(ctx, rm.gapDp));

        View mediaCard = buildMediaCard(host, false);
        col.addView(mediaCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 195)));
        col.addView(UiFactory.vSpacer(ctx, rm.gapDp));

        View phoneCard = buildPhoneCard(host, true);
        col.addView(phoneCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 88)));

        if (host.state.showStatusStrip) {
            col.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            col.addView(buildBtStripCard(host));
            if (host.state.showProjectionCard) {
                col.addView(UiFactory.vSpacer(ctx, rm.gapDp));
                col.addView(buildProjectionStripCard(host));
            }
            if (host.state.showTpmsCard) {
                col.addView(UiFactory.vSpacer(ctx, rm.gapDp));
                col.addView(buildTpmsStripCard(host));
            }
        }
        sv.addView(col);
        return sv;
    }

    private static View buildMapCard(final ScreenHost host, boolean compact) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        FrameLayout frame = new FrameLayout(ctx);
        frame.setClickable(true);
        frame.setFocusable(true);
        frame.setContentDescription("Mở trang dẫn đường");
        frame.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.actions.navigate(LauncherState.Screen.NAVIGATION);
            }
        });

        frame.addView(new MapPreviewView(ctx, pal, rm), new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        int inset = UiFactory.dp(ctx, compact ? 14 : 18);

        String badgeText = host.caps.mapsInstalled ? "Google Maps" : "Bản đồ";
        LinearLayout topPill = UiFactory.statusPill(ctx, badgeText, R.drawable.ic_map,
                pal.dark ? 0xE013191C : 0xF0FFFFFF, pal.cardStroke,
                pal.textPrimary, pal.primary, rm.sp(15f), null);
        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        topLp.setMargins(inset, inset, inset, inset);
        frame.addView(topPill, topLp);

        // Top-right circular map shortcut button (matching Stitch 01-v6.jpg)
        if (!compact) {
            LinearLayout topRightBtn = new LinearLayout(ctx);
            topRightBtn.setGravity(Gravity.CENTER);
            topRightBtn.setBackground(UiFactory.rippleRoundRect(ctx,
                    pal.dark ? 0xCC13191C : 0xEBF5F8F8, pal.cardStroke, 1f, 999f, pal.rippleColor));
            topRightBtn.setClickable(true);
            topRightBtn.setFocusable(true);
            topRightBtn.setContentDescription("Mở chi tiết dẫn đường");
            topRightBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    host.actions.navigate(LauncherState.Screen.NAVIGATION);
                }
            });
            topRightBtn.addView(UiFactory.icon(ctx, R.drawable.ic_layout, 18, pal.primary));
            FrameLayout.LayoutParams trLp = new FrameLayout.LayoutParams(
                    UiFactory.dp(ctx, 38), UiFactory.dp(ctx, 38), Gravity.TOP | Gravity.END);
            trLp.setMargins(inset, inset, inset, inset);
            frame.addView(topRightBtn, trLp);
        }

        // Bottom overlay row: "Bản đồ" left, mint "Mở bản đồ" CTA right
        LinearLayout bottomRow = new LinearLayout(ctx);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout labelCol = new LinearLayout(ctx);
        labelCol.setOrientation(LinearLayout.VERTICAL);
        labelCol.addView(UiFactory.singleLine(
                UiFactory.title(ctx, "Bản đồ", rm.sp(compact ? 22f : 30.5f), pal.textPrimary, true)));
        if (compact) {
            labelCol.addView(UiFactory.vSpacer(ctx, 2));
            labelCol.addView(UiFactory.singleLine(
                    UiFactory.body(ctx, host.caps.isPackageAvailableForSlot("maps") ? "Mở dẫn đường" : "Chưa cài ứng dụng",
                            rm.sp(13.5f), pal.textSecondary)));
        }
        bottomRow.addView(labelCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        String ctaLabel = compact ? "Mở" : "Mở bản đồ";
        LinearLayout cta = UiFactory.pillButton(ctx, pal, rm, ctaLabel,
                compact ? R.drawable.ic_external : R.drawable.ic_nav, true,
                compact ? 15.5f : 19f,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.actions.launchMaps();
                    }
                });
        bottomRow.addView(cta);

        int insetH = UiFactory.dp(ctx, compact ? 14 : 22);
        int insetBottom = UiFactory.dp(ctx, compact ? 14 : 18);
        FrameLayout.LayoutParams botLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        botLp.setMargins(insetH, inset, insetH, insetBottom);
        frame.addView(bottomRow, botLp);

        return frame;
    }

    private static View buildMediaCard(final ScreenHost host, boolean expanded) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        boolean tight = rm.compactHeight && !expanded;
        LinearLayout card = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, expanded ? (rm.compactHeight ? 14 : 22) : (tight ? 10 : 20));
        card.setPadding(pad, pad, pad, pad);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.actions.navigate(LauncherState.Screen.AUDIO_PLAYER);
            }
        });

        // Header row: headphones circle + title/subtitle + optional open pill
        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        if (host.track != null && host.track.cover != null) {
            int coverPx = UiFactory.dp(ctx, expanded ? (rm.compactHeight ? 72 : 96) : (tight ? 48 : 60));
            hdr.addView(UiFactory.coverImage(ctx, host.track.cover, 10f), new LinearLayout.LayoutParams(coverPx, coverPx));
        } else {
            hdr.addView(UiFactory.iconCircle(ctx, R.drawable.ic_headphones,
                    expanded ? 56 : (tight ? 42 : 52), expanded ? 28 : (tight ? 21 : 25),
                    pal.audioCircleBg, pal.audioIconTint));
        }
        hdr.addView(UiFactory.hSpacer(ctx, tight ? 10 : 15));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        String sourceTitle = audioSourceLabel(host.state.preferredAudioId);
        String mainLine = host.track != null ? host.track.title : sourceTitle;
        textCol.addView(UiFactory.singleLine(
                UiFactory.title(ctx, mainLine, rm.sp(expanded ? 30f : (tight ? 23f : 27f)), pal.textPrimary, true)));
        textCol.addView(UiFactory.vSpacer(ctx, 2));
        boolean playing = host.isPlaying();
        String statusSub = playing ? "Đang phát" : "Chưa phát nhạc";
        if (host.track != null) statusSub = host.track.artist.isEmpty() ? (playing ? "Đang phát" : "Tạm dừng") : host.track.artist;
        textCol.addView(UiFactory.singleLine(
                UiFactory.body(ctx, statusSub, rm.sp(16f), pal.textSecondary)));
        hdr.addView(textCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (expanded) {
            hdr.addView(UiFactory.hSpacer(ctx, 10));
            hdr.addView(UiFactory.pillButton(ctx, pal, rm, host.track != null || rm.compactHeight ? "Mở" : "Mở " + sourceTitle, 0, false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.launchPreferredAudio(); }
                    }));
        }
        card.addView(hdr);

        // Flexible spacer pushes controls to lower edge (matching 01-v6 / 02-v6)
        if (tight) card.addView(UiFactory.vSpacer(ctx, 6));
        // Space, unlike View, stays at 0 height when the card wraps its content.
        View flex = new Space(ctx);
        card.addView(flex, new LinearLayout.LayoutParams(1, 0, 1f));

        // Media transport buttons row: Prev | Mint Play/Pause | Next
        LinearLayout controls = new LinearLayout(ctx);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        int ctrlH = UiFactory.dp(ctx, expanded ? (rm.compactHeight ? 72 : 84) : (rm.compactHeight ? rm.minTouchTargetDp : (rm.heightDp >= 680 ? 78 : 66)));

        controls.addView(buildMediaKeyTile(host, R.drawable.ic_prev, expanded ? "Bài trước" : null,
                false, KeyEvent.KEYCODE_MEDIA_PREVIOUS),
                UiFactory.weightCol(0, ctrlH, 1f));
        controls.addView(UiFactory.hSpacer(ctx, 12));
        controls.addView(buildMediaKeyTile(host, playing ? R.drawable.ic_pause : R.drawable.ic_play,
                expanded ? (playing ? "Tạm dừng" : "Phát") : null,
                true, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
                UiFactory.weightCol(0, ctrlH, 1.15f));
        controls.addView(UiFactory.hSpacer(ctx, 12));
        controls.addView(buildMediaKeyTile(host, R.drawable.ic_next, expanded ? "Bài tiếp" : null,
                false, KeyEvent.KEYCODE_MEDIA_NEXT),
                UiFactory.weightCol(0, ctrlH, 1f));
        card.addView(controls);

        return card;
    }

    private static View buildMediaKeyTile(final ScreenHost host, int iconRes, String label,
                                          boolean primary, final int keyCode) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        int bg = primary ? pal.primary : pal.cardElevated;
        int fg = primary ? pal.onPrimary : pal.textPrimary;
        int stroke = primary ? 0 : pal.cardStroke;
        tile.setBackground(UiFactory.rippleRoundRect(ctx, bg, stroke, primary ? 0f : 1f, 20f, pal.rippleColor));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setContentDescription(label != null ? label : (primary ? "Phát hoặc tạm dừng" : "Điều khiển nhạc"));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.actions.sendMediaKey(keyCode); }
        });
        tile.addView(UiFactory.icon(ctx, iconRes, primary ? 30 : 27, fg));
        if (label != null) {
            tile.addView(UiFactory.vSpacer(ctx, 5));
            TextView tv = UiFactory.singleLine(UiFactory.title(ctx, label, rm.sp(14f), fg, primary));
            tv.setGravity(Gravity.CENTER);
            tile.addView(tv, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return tile;
    }

    private static View buildPhoneCard(final ScreenHost host, boolean compact) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout card = UiFactory.clickableCard(ctx, pal, rm.cardRadiusDp, false, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE); }
                });
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int pad = UiFactory.dp(ctx, rm.compactHeight ? 8 : (compact ? 14 : 20));
        card.setPadding(pad, pad, pad, pad);

        card.addView(UiFactory.iconCircle(ctx, R.drawable.ic_phone, rm.compactHeight ? 44 : 54, rm.compactHeight ? 22 : 26,
                pal.phoneCircleBg, pal.phoneIconTint));
        card.addView(UiFactory.hSpacer(ctx, 16));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiFactory.singleLine(
                UiFactory.title(ctx, "Điện thoại", rm.sp(rm.compactHeight ? 24f : 29.5f), pal.textPrimary, true)));
        col.addView(UiFactory.vSpacer(ctx, 2));
        String sub = host.caps.hasDialerIntent
                ? ("Gọi điện")
                : "Chưa gọi được trên xe này";
        col.addView(UiFactory.singleLine(UiFactory.body(ctx, sub, rm.sp(16.5f), pal.textSecondary)));
        card.addView(col, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(UiFactory.icon(ctx, R.drawable.ic_chevron, 26, pal.textSecondary));
        return card;
    }

    private static View buildClockCard(ScreenHost host, String clockText, String dateText) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int pad = UiFactory.dp(ctx, 26);
        card.setPadding(pad, pad, pad, pad);
        TextView clock = UiFactory.title(ctx, clockText, rm.sp(60f), pal.textPrimary, true);
        clock.setTag("minimal_clock");
        card.addView(clock);
        card.addView(UiFactory.vSpacer(ctx, 8));
        TextView date = UiFactory.body(ctx, dateText, rm.sp(21f), pal.textSecondary);
        date.setTag("minimal_date");
        card.addView(date);
        return card;
    }

    private static View buildMinimalRow(ScreenHost host, String title, String subtitle,
                                        int iconRes, int circleBg, int iconTint,
                                        View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.clickableCard(ctx, pal, rm.cardRadiusDp, false, false, onClick);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int pad = UiFactory.dp(ctx, rm.compactHeight ? 6 : 20);
        int padSide = UiFactory.dp(ctx, rm.compactHeight ? 12 : 20);
        card.setPadding(padSide, pad, padSide, pad);
        card.addView(UiFactory.iconCircle(ctx, iconRes, rm.compactHeight ? 44 : 54, rm.compactHeight ? 22 : 26, circleBg, iconTint));
        card.addView(UiFactory.hSpacer(ctx, 18));
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiFactory.singleLine(UiFactory.title(ctx, title, rm.sp(24f), pal.textPrimary, true)));
        col.addView(UiFactory.vSpacer(ctx, 4));
        col.addView(UiFactory.singleLine(UiFactory.body(ctx, subtitle, rm.sp(15f), pal.textSecondary)));
        card.addView(col, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(UiFactory.icon(ctx, R.drawable.ic_external, 22, pal.textSecondary));
        return card;
    }

    private static View buildBottomStatusStrip(final ScreenHost host) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;
        int stripH = UiFactory.dp(ctx, rm.compactHeight ? 64 : (rm.heightDp >= 680 ? 116 : 94));

        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, stripH));

        // A wide header already shows Bluetooth and opens its screen, so the camera takes this place.
        boolean camera = host.caps.camera360Installed && rm.widthDp >= ResponsiveMetrics.HEADER_STATUS_MIN_DP;
        strip.addView(camera ? projectionButton(host, "Camera 360", "", R.drawable.ic_camera, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchCamera360(); }
                }) : buildBtStripCard(host),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, camera ? 0.80f : 1.00f));
        if (host.state.showProjectionCard) {
            strip.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            strip.addView(buildProjectionStripCard(host),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, rm.compactHeight ? 1.45f : 1.04f));
        }
        if (host.state.showTpmsCard) {
            strip.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            strip.addView(buildTpmsStripCard(host),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, rm.compactHeight ? 1.10f : 2.10f));
        }
        return strip;
    }

    private static View buildBtStripCard(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.clickableCardSubtle(ctx, pal, 22f,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.BLUETOOTH); }
                });
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int padH = UiFactory.dp(ctx, rm.compactHeight ? 12 : 18);
        int padV = UiFactory.dp(ctx, rm.compactHeight ? 6 : 10);
        card.setPadding(padH, padV, padH, padV);
        card.addView(UiFactory.iconCircle(ctx, R.drawable.ic_bluetooth, rm.compactHeight ? 36 : 44, rm.compactHeight ? 18 : 22, pal.btCircleBg, pal.btIconTint));
        card.addView(UiFactory.hSpacer(ctx, rm.compactHeight ? 8 : 14));
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiFactory.singleLine(UiFactory.title(ctx, "Bluetooth", rm.sp(19.5f), pal.textPrimary, false)));
        col.addView(UiFactory.vSpacer(ctx, 2));
        String status = host.caps.bluetoothStatus();
        col.addView(UiFactory.singleLine(UiFactory.body(ctx, status, rm.sp(rm.compactHeight ? 13.5f : 15.5f),
                host.caps.hasBluetoothFeature ? pal.primary : pal.textMuted)));
        card.addView(col, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return card;
    }

    /** Two buttons in one slot: each opens its phone projection directly. */
    private static View buildProjectionStripCard(final ScreenHost host) {
        LinearLayout row = new LinearLayout(host.context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(projectionButton(host, "CarPlay", "carplay", R.drawable.ic_cast, host.caps.diplayInstalled,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchCarPlay(); }
                }), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        row.addView(UiFactory.hSpacer(host.context, host.rm.gapDp));
        row.addView(projectionButton(host, "Android Auto", "android_auto", R.drawable.ic_car_front, host.caps.canOpenAndroidAuto(),
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchAndroidAuto(); }
                }), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        return row;
    }

    private static View projectionButton(ScreenHost host, String label, String logo, int iconRes, boolean installed,
                                         View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.clickableCardSubtle(ctx, pal, 22f, onClick);
        card.setGravity(Gravity.CENTER);
        int pad = UiFactory.dp(ctx, rm.compactHeight ? 4 : 10);
        card.setPadding(pad, pad, pad, pad);
        card.setContentDescription(installed ? label : label + " - Chưa cài đặt");
        int iconDp = rm.compactHeight ? 28 : 36;
        View icon = logo.isEmpty() ? null : UiFactory.brandLogo(ctx, logo, iconDp);
        card.addView(icon != null ? icon
                : UiFactory.icon(ctx, iconRes, iconDp, installed ? pal.btIconTint : pal.textMuted));
        card.addView(UiFactory.vSpacer(ctx, rm.compactHeight ? 3 : 6));
        TextView name = UiFactory.title(ctx, label, rm.sp(rm.compactHeight ? 16.5f : 18.5f),
                installed ? pal.textPrimary : pal.textMuted, false);
        name.setGravity(Gravity.CENTER);
        card.addView(UiFactory.singleLine(name));
        return card;
    }

    /** Front value above rear value for one side of the car. */
    private static View wheelValues(ScreenHost host, String front, String rear) {
        LinearLayout col = new LinearLayout(host.context);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(UiFactory.singleLine(UiFactory.title(host.context, front, host.rm.sp(17f), host.pal.textPrimary, true)));
        col.addView(UiFactory.singleLine(UiFactory.title(host.context, rear, host.rm.sp(17f), host.pal.textPrimary, true)));
        return col;
    }

    /** Rebuilt on its own when tire values change, so the rest of Home stays untouched. */
    public static View buildTpmsStripCard(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        CapabilityPolicy.TpmsSnapshot tpms = host.tpms;

        LinearLayout card = UiFactory.clickableCardSubtle(ctx, pal, 22f,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.openTpms(); }
                });
        card.setTag(TAG_TPMS_CARD);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int padV = UiFactory.dp(ctx, rm.compactHeight ? 6 : 10);
        card.setPadding(UiFactory.dp(ctx, rm.compactHeight ? 14 : 22), padV,
                UiFactory.dp(ctx, rm.compactHeight ? 10 : 18), padV);

        LinearLayout left = new LinearLayout(ctx);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(UiFactory.singleLine(UiFactory.title(ctx, "Áp suất lốp",
                rm.sp(rm.compactHeight && tpms.available ? 16f : 20.5f), pal.textPrimary, false)));
        left.addView(UiFactory.vSpacer(ctx, 3));
        left.addView(UiFactory.singleLine(UiFactory.body(ctx,
                tpms.statusLabel, rm.sp(rm.compactHeight && tpms.hasAlert() ? 13f : 15.5f),
                tpms.hasAlert() ? pal.amberText
                        : tpms.available || host.caps.tpmsAppInstalled ? pal.primary : pal.textMuted)));
        card.addView(left, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        if (rm.compactHeight && tpms.available) {
            card.addView(wheelValues(host, tpms.frontLeft, tpms.rearLeft));
            card.addView(UiFactory.hSpacer(ctx, 12));
            card.addView(wheelValues(host, tpms.frontRight, tpms.rearRight));
        }
        if (!rm.compactHeight) {
            int wheelColor = pal.dark ? 0xFFE6ECEB : pal.textSecondary;
            LinearLayout leftLabels = new LinearLayout(ctx);
            leftLabels.setOrientation(LinearLayout.VERTICAL);
            leftLabels.setGravity(Gravity.END);
            leftLabels.addView(UiFactory.singleLine(UiFactory.title(ctx, "Trước trái: " + tpms.frontLeft, rm.sp(14.5f), wheelColor, false)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            leftLabels.addView(UiFactory.vSpacer(ctx, 8));
            leftLabels.addView(UiFactory.singleLine(UiFactory.title(ctx, "Sau trái: " + tpms.rearLeft, rm.sp(14.5f), wheelColor, false)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            card.addView(leftLabels, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            card.addView(UiFactory.hSpacer(ctx, 14));

            int carW = UiFactory.dp(ctx, rm.heightDp >= 680 ? 64 : 52);
            int carH = UiFactory.dp(ctx, rm.heightDp >= 680 ? 90 : 72);
            FrameLayout carBox = new FrameLayout(ctx);
            carBox.setBackground(UiFactory.roundRect(ctx, pal.carMatteBg, 0, 0f, 16f));
            carBox.setClipToOutline(true);
            ImageView carIv = new ImageView(ctx);
            WallpaperLoader.loadDrawableAsync(ctx, carIv, R.drawable.car_top_silhouette, 180);
            carIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            carIv.setPadding(UiFactory.dp(ctx, 3), UiFactory.dp(ctx, 3), UiFactory.dp(ctx, 3), UiFactory.dp(ctx, 3));
            carBox.addView(carIv, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            card.addView(carBox, new LinearLayout.LayoutParams(carW, carH));
            card.addView(UiFactory.hSpacer(ctx, 14));

            LinearLayout rightLabels = new LinearLayout(ctx);
            rightLabels.setOrientation(LinearLayout.VERTICAL);
            rightLabels.addView(UiFactory.singleLine(UiFactory.title(ctx, "Trước phải: " + tpms.frontRight, rm.sp(14.5f), wheelColor, false)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            rightLabels.addView(UiFactory.vSpacer(ctx, 8));
            rightLabels.addView(UiFactory.singleLine(UiFactory.title(ctx, "Sau phải: " + tpms.rearRight, rm.sp(14.5f), wheelColor, false)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            card.addView(rightLabels, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return card;
    }

    public static String audioSourceLabel(String id) {
        if ("spotify".equals(id)) return "Spotify";
        if ("local_audio".equals(id)) return "Nhạc trong máy";
        return "YouTube Music";
    }
}
