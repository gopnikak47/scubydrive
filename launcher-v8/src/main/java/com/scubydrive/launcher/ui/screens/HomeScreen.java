package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.CapabilityPolicy;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.MapSchematicView;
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
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.05f));
            right.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            right.addView(buildPhoneCard(host, false), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.95f));
            mainRow.addView(right, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        } else if (state.homePreset == LauncherState.HomePreset.MINIMAL) {
            mainRow.addView(buildClockCard(host, clockText, dateText),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.96f));
            mainRow.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            LinearLayout right = new LinearLayout(ctx);
            right.setOrientation(LinearLayout.VERTICAL);
            right.addView(buildMinimalRow(host, "Bản đồ",
                    host.caps.isPackageAvailableForSlot("maps") ? "Mở bản đồ đã cài" : "Chưa cài ứng dụng bản đồ",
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
                    host.caps.hasDialerIntent ? "Mở giao diện quay số hệ thống" : "Chưa có ứng dụng quay số",
                    R.drawable.ic_phone, host.pal.phoneCircleBg, host.pal.phoneIconTint,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE); }
                    }),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            mainRow.addView(right, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.38f));
        } else {
            // Default NAVIGATION preset matching 01-v6.jpg
            mainRow.addView(buildMapCard(host, false),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.38f));
            mainRow.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            LinearLayout right = new LinearLayout(ctx);
            right.setOrientation(LinearLayout.VERTICAL);
            right.addView(buildMediaCard(host, false), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.28f));
            right.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            right.addView(buildPhoneCard(host, false), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.72f));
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

        MapSchematicView map = new MapSchematicView(ctx, pal.dark, rm.cardRadiusDp);
        frame.addView(map, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Top badge row (truthful label: schematic preview, not live Google Maps tiles)
        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        String badgeText = host.caps.mapsInstalled ? "Google Maps · Sẵn sàng" : "Sơ đồ minh họa";
        topRow.addView(UiFactory.statusPill(ctx, badgeText, R.drawable.ic_nav,
                pal.dark ? 0xD9171E21 : 0xEBFFFFFF, pal.cardStroke,
                pal.textPrimary, pal.primary, rm.sp(13f), null));
        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        int inset = UiFactory.dp(ctx, compact ? 14 : 18);
        topLp.setMargins(inset, inset, inset, inset);
        frame.addView(topRow, topLp);

        // Bottom overlay row: "Bản đồ" left, mint "Mở bản đồ" CTA right
        LinearLayout bottomRow = new LinearLayout(ctx);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.BOTTOM);

        LinearLayout labelCol = new LinearLayout(ctx);
        labelCol.setOrientation(LinearLayout.VERTICAL);
        labelCol.addView(UiFactory.singleLine(
                UiFactory.title(ctx, "Bản đồ", rm.sp(compact ? 22f : 27f), pal.textPrimary, true)));
        if (compact) {
            labelCol.addView(UiFactory.vSpacer(ctx, 3));
            labelCol.addView(UiFactory.singleLine(
                    UiFactory.body(ctx, host.caps.isPackageAvailableForSlot("maps") ? "Mở dẫn đường" : "Chưa cài ứng dụng",
                            rm.sp(13.5f), pal.textSecondary)));
        }
        bottomRow.addView(labelCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        String ctaLabel = compact ? "Mở" : "Mở bản đồ";
        LinearLayout cta = UiFactory.pillButton(ctx, pal, rm, ctaLabel,
                compact ? R.drawable.ic_external : R.drawable.ic_nav, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.actions.launchMaps();
                    }
                });
        bottomRow.addView(cta);

        FrameLayout.LayoutParams botLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM);
        botLp.setMargins(inset, inset, inset, inset);
        frame.addView(bottomRow, botLp);

        return frame;
    }

    private static View buildMediaCard(final ScreenHost host, boolean expanded) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout card = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, expanded ? 22 : 18);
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
        hdr.addView(UiFactory.iconCircle(ctx, R.drawable.ic_headphones, expanded ? 52 : 44, expanded ? 26 : 22,
                pal.audioCircleBg, pal.audioIconTint));
        hdr.addView(UiFactory.hSpacer(ctx, 14));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        String sourceTitle = audioSourceLabel(host.state.preferredAudioId);
        textCol.addView(UiFactory.singleLine(
                UiFactory.title(ctx, sourceTitle, rm.sp(expanded ? 24f : 21f), pal.textPrimary, true)));
        textCol.addView(UiFactory.vSpacer(ctx, 4));
        boolean playing = host.caps.isMusicActive();
        String statusSub = playing ? "Âm thanh đang phát · Chạm để mở" : "Chưa phát nhạc · Chạm để chọn nguồn";
        textCol.addView(UiFactory.singleLine(
                UiFactory.body(ctx, statusSub, rm.sp(13.5f), pal.textSecondary)));
        hdr.addView(textCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (expanded) {
            hdr.addView(UiFactory.hSpacer(ctx, 10));
            hdr.addView(UiFactory.pillButton(ctx, pal, rm, "Mở " + sourceTitle, 0, false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.launchPreferredAudio(); }
                    }));
        }
        card.addView(hdr);

        // Flexible spacer pushes controls to lower edge (matching 01-v6 / 02-v6)
        View flex = new View(ctx);
        card.addView(flex, new LinearLayout.LayoutParams(1, 0, 1f));

        if (expanded) {
            TextView note = UiFactory.body(ctx,
                    "Điều khiển qua phím media chuẩn Android · Không nhúng video khi lái xe",
                    rm.sp(13.5f), pal.textMuted);
            card.addView(note);
            card.addView(UiFactory.vSpacer(ctx, 14));
        }

        // Media transport buttons row: Prev | Mint Play/Pause | Next
        LinearLayout controls = new LinearLayout(ctx);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        int ctrlH = UiFactory.dp(ctx, expanded ? 84 : (rm.compactHeight ? 54 : 68));

        controls.addView(buildMediaKeyTile(host, R.drawable.ic_prev, expanded ? "Bài trước" : null,
                false, KeyEvent.KEYCODE_MEDIA_PREVIOUS),
                UiFactory.weightCol(0, ctrlH, 1f));
        controls.addView(UiFactory.hSpacer(ctx, 10));
        controls.addView(buildMediaKeyTile(host, playing ? R.drawable.ic_pause : R.drawable.ic_play,
                expanded ? (playing ? "Tạm dừng" : "Phát") : null,
                true, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
                UiFactory.weightCol(0, ctrlH, 1.15f));
        controls.addView(UiFactory.hSpacer(ctx, 10));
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
        tile.setBackground(UiFactory.rippleRoundRect(ctx, bg, stroke, primary ? 0f : 1f, 18f, pal.rippleColor));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setContentDescription(label != null ? label : (primary ? "Phát hoặc tạm dừng" : "Điều khiển nhạc"));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.actions.sendMediaKey(keyCode); }
        });
        tile.addView(UiFactory.icon(ctx, iconRes, primary ? 28 : 24, fg));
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
        int pad = UiFactory.dp(ctx, compact ? 14 : 18);
        card.setPadding(pad, pad, pad, pad);

        card.addView(UiFactory.iconCircle(ctx, R.drawable.ic_phone, 46, 22,
                pal.phoneCircleBg, pal.phoneIconTint));
        card.addView(UiFactory.hSpacer(ctx, 14));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiFactory.singleLine(
                UiFactory.title(ctx, "Điện thoại", rm.sp(21f), pal.textPrimary, true)));
        col.addView(UiFactory.vSpacer(ctx, 4));
        String sub = host.caps.hasDialerIntent
                ? "Gọi rảnh tay · Mở quay số"
                : "Chưa có ứng dụng quay số";
        col.addView(UiFactory.singleLine(UiFactory.body(ctx, sub, rm.sp(13.5f), pal.textSecondary)));
        card.addView(col, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(UiFactory.icon(ctx, R.drawable.ic_chevron, 24, pal.textSecondary));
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
        int pad = UiFactory.dp(ctx, 20);
        card.setPadding(pad, pad, pad, pad);
        card.addView(UiFactory.iconCircle(ctx, iconRes, 54, 26, circleBg, iconTint));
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

    private static View buildBottomStatusStrip(ScreenHost host) {
        Context ctx = host.context;
        ResponsiveMetrics rm = host.rm;
        int stripH = UiFactory.dp(ctx, rm.compactHeight ? 68 : 88);

        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, stripH));

        strip.addView(buildBtStripCard(host), UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.0f));
        if (host.state.showProjectionCard) {
            strip.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            strip.addView(buildProjectionStripCard(host),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.15f));
        }
        if (host.state.showTpmsCard) {
            strip.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            strip.addView(buildTpmsStripCard(host),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.9f));
        }
        return strip;
    }

    private static View buildBtStripCard(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.clickableCard(ctx, pal, 20f, false, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.BLUETOOTH); }
                });
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 10));
        card.addView(UiFactory.iconCircle(ctx, R.drawable.ic_bluetooth, 36, 19, pal.btCircleBg, pal.btIconTint));
        card.addView(UiFactory.hSpacer(ctx, 12));
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiFactory.singleLine(UiFactory.title(ctx, "Bluetooth", rm.sp(15.5f), pal.textPrimary, true)));
        col.addView(UiFactory.vSpacer(ctx, 3));
        String status = CapabilityPolicy.bluetoothStatusShort(
                host.caps.hasBluetoothFeature, host.caps.hasBluetoothSettingsIntent);
        col.addView(UiFactory.singleLine(UiFactory.body(ctx, status, rm.sp(12.5f),
                host.caps.hasBluetoothFeature ? pal.primary : pal.textMuted)));
        card.addView(col, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return card;
    }

    private static View buildProjectionStripCard(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        LinearLayout card = UiFactory.clickableCard(ctx, pal, 20f, false, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                });
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 10));
        card.addView(UiFactory.iconCircle(ctx, R.drawable.ic_cast, 36, 19, pal.btCircleBg, pal.btIconTint));
        card.addView(UiFactory.hSpacer(ctx, 12));
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(UiFactory.singleLine(UiFactory.title(ctx, "CarPlay / Android Auto", rm.sp(14.5f), pal.textPrimary, true)));
        col.addView(UiFactory.vSpacer(ctx, 3));
        String sub = host.caps.androidAutoInstalled ? "Android Auto có sẵn" : "Chưa xác minh";
        col.addView(UiFactory.singleLine(UiFactory.body(ctx, sub, rm.sp(12.5f),
                host.caps.androidAutoInstalled ? pal.primary : pal.textMuted)));
        card.addView(col, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(UiFactory.icon(ctx, R.drawable.ic_chevron, 20, pal.textMuted));
        return card;
    }

    private static View buildTpmsStripCard(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        CapabilityPolicy.TpmsSnapshot tpms = CapabilityPolicy.resolveTpmsState();

        LinearLayout card = UiFactory.clickableCard(ctx, pal, 20f, false, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.TPMS); }
                });
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 8), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 8));

        card.addView(UiFactory.iconCircle(ctx, R.drawable.ic_tpms, 36, 19, pal.btCircleBg, pal.btIconTint));
        card.addView(UiFactory.hSpacer(ctx, 12));

        LinearLayout left = new LinearLayout(ctx);
        left.setOrientation(LinearLayout.VERTICAL);
        left.addView(UiFactory.singleLine(UiFactory.title(ctx, "Áp suất lốp", rm.sp(16f), pal.textPrimary, true)));
        left.addView(UiFactory.vSpacer(ctx, 3));
        left.addView(UiFactory.singleLine(UiFactory.body(ctx, tpms.statusLabel, rm.sp(12.5f), pal.textMuted)));
        card.addView(left, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        if (!rm.compactHeight) {
            LinearLayout leftLabels = new LinearLayout(ctx);
            leftLabels.setOrientation(LinearLayout.VERTICAL);
            leftLabels.setGravity(Gravity.END);
            leftLabels.addView(UiFactory.singleLine(UiFactory.body(ctx, "Trước trái: " + tpms.frontLeft, rm.sp(12f), pal.textSecondary)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            leftLabels.addView(UiFactory.vSpacer(ctx, 6));
            leftLabels.addView(UiFactory.singleLine(UiFactory.body(ctx, "Sau trái: " + tpms.rearLeft, rm.sp(12f), pal.textSecondary)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            card.addView(leftLabels, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            card.addView(UiFactory.hSpacer(ctx, 10));

            FrameLayout carBox = new FrameLayout(ctx);
            carBox.setBackground(UiFactory.roundRect(ctx, pal.carMatteBg, pal.cardStroke, 1f, 12f));
            carBox.setClipToOutline(true);
            ImageView carIv = new ImageView(ctx);
            carIv.setImageBitmap(WallpaperLoader.decodeSampled(ctx, R.drawable.car_top_silhouette, 140));
            carIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            carIv.setPadding(UiFactory.dp(ctx, 2), UiFactory.dp(ctx, 2), UiFactory.dp(ctx, 2), UiFactory.dp(ctx, 2));
            carBox.addView(carIv, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            card.addView(carBox, new LinearLayout.LayoutParams(UiFactory.dp(ctx, 48), UiFactory.dp(ctx, 64)));
            card.addView(UiFactory.hSpacer(ctx, 10));

            LinearLayout rightLabels = new LinearLayout(ctx);
            rightLabels.setOrientation(LinearLayout.VERTICAL);
            rightLabels.addView(UiFactory.singleLine(UiFactory.body(ctx, "Trước phải: " + tpms.frontRight, rm.sp(12f), pal.textSecondary)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            rightLabels.addView(UiFactory.vSpacer(ctx, 6));
            rightLabels.addView(UiFactory.singleLine(UiFactory.body(ctx, "Sau phải: " + tpms.rearRight, rm.sp(12f), pal.textSecondary)),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            card.addView(rightLabels, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        return card;
    }

    public static String audioSourceLabel(String id) {
        if ("spotify".equals(id)) return "Spotify";
        if ("local_audio".equals(id)) return "Nhạc cục bộ";
        return "YouTube Music";
    }
}
