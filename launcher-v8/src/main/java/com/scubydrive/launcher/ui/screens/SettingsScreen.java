package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.config.PlanConfig;
import com.scubydrive.launcher.model.AutoProjection;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;
import com.scubydrive.launcher.ui.WallpaperLoader;

import java.util.List;

/**
 * Native V8 Settings suite:
 * - Main Settings (ref: 06-v6.jpg)
 * - Wallpaper Picker (ref: 09-v6.jpg)
 * - Home Layout Editor (ref: 04-v6.jpg)
 * - App Order Editor
 */
public final class SettingsScreen {
    private SettingsScreen() {}

    public static View buildMain(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        // Left sidebar matching 06-v6.jpg
        if (rm.twoPane) {
            LinearLayout sidebar = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
            int pad = UiFactory.dp(ctx, rm.compactHeight ? 10 : 16);
            int itemGap = rm.compactHeight ? 5 : 8;
            sidebar.setPadding(pad, pad, pad, pad);

            sidebar.addView(sideItem(host, rm.compactHeight ? "Giao diện" : "Giao diện & Hình nền", R.drawable.ic_palette, true,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.WALLPAPER_PICKER); }
                    }));
            sidebar.addView(UiFactory.vSpacer(ctx, itemGap));
            sidebar.addView(sideItem(host, "Cỡ chữ", R.drawable.ic_font, false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            LauncherState.FontPreset next = host.state.fontPreset == LauncherState.FontPreset.NORMAL
                                    ? LauncherState.FontPreset.LARGE : LauncherState.FontPreset.NORMAL;
                            host.actions.applyFont(next);
                        }
                    }));
            sidebar.addView(UiFactory.vSpacer(ctx, itemGap));
            sidebar.addView(sideItem(host, rm.compactHeight ? "Trang chủ" : "Sắp xếp Trang chủ", R.drawable.ic_layout, false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.HOME_EDITOR); }
                    }));
            sidebar.addView(UiFactory.vSpacer(ctx, itemGap));
            sidebar.addView(sideItem(host, rm.compactHeight ? "Xếp ứng dụng" : "Sắp xếp ứng dụng", R.drawable.ic_apps, false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.APP_ORDER_EDITOR); }
                    }));
            sidebar.addView(UiFactory.vSpacer(ctx, itemGap));
            sidebar.addView(sideItem(host, rm.compactHeight ? "Điện thoại" : "Kết nối điện thoại", R.drawable.ic_cast, false,
                    new View.OnClickListener() {
                        @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                    }));

            sidebar.addView(new View(ctx), new LinearLayout.LayoutParams(1, 0, 1f));

            LinearLayout warn = new LinearLayout(ctx);
            warn.setOrientation(LinearLayout.HORIZONTAL);
            warn.setGravity(Gravity.CENTER_VERTICAL);
            warn.setBackground(UiFactory.roundRect(ctx, pal.amberBg, pal.amberStroke, 1f, 16f));
            warn.setPadding(UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 12));
            warn.addView(UiFactory.icon(ctx, R.drawable.ic_info, 18, pal.amberText));
            warn.addView(UiFactory.hSpacer(ctx, 10));
            warn.addView(UiFactory.body(ctx, "Chỉ chỉnh khi xe đã đỗ.",
                    rm.sp(12.5f), pal.amberText));
            // Five items fill a short display; squeezing the note in would crush the last one.
            if (!rm.compactHeight) sidebar.addView(warn);

            root.addView(sidebar, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.72f));
            root.addView(UiFactory.hSpacer(ctx, rm.gapDp));
        }

        // Right settings panel matching 06-v6.jpg
        ScrollView sv = new ScrollView(ctx);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout panel = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 18);
        panel.setPadding(pad, pad, pad, pad);

        // Row 1: Display Theme & Wallpaper
        LinearLayout themeActions = new LinearLayout(ctx);
        themeActions.setOrientation(LinearLayout.HORIZONTAL);
        themeActions.setGravity(Gravity.CENTER_VERTICAL);
        themeActions.addView(toggleChip(host, "Sáng", host.state.theme == LauncherState.ThemeMode.LIGHT,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.applyTheme(LauncherState.ThemeMode.LIGHT); }
                }));
        themeActions.addView(UiFactory.hSpacer(ctx, 8));
        themeActions.addView(toggleChip(host, "Tối", host.state.theme == LauncherState.ThemeMode.DARK,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.applyTheme(LauncherState.ThemeMode.DARK); }
                }));
        themeActions.addView(UiFactory.hSpacer(ctx, 8));
        themeActions.addView(toggleChip(host, "Hình nền", false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.WALLPAPER_PICKER); }
                }));
        panel.addView(settingsRow(host, "Chế độ hiển thị",
                "Hình nền: " + WallpaperLoader.labelFor(host.state.wallpaperId), themeActions));
        panel.addView(UiFactory.vSpacer(ctx, 10));

        // Row 2: Font size
        LinearLayout fontActions = new LinearLayout(ctx);
        fontActions.setOrientation(LinearLayout.HORIZONTAL);
        fontActions.addView(toggleChip(host, "Vừa", host.state.fontPreset == LauncherState.FontPreset.NORMAL,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.applyFont(LauncherState.FontPreset.NORMAL); }
                }));
        fontActions.addView(UiFactory.hSpacer(ctx, 8));
        fontActions.addView(toggleChip(host, "Lớn", host.state.fontPreset == LauncherState.FontPreset.LARGE,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.applyFont(LauncherState.FontPreset.LARGE); }
                }));
        panel.addView(settingsRow(host, "Cỡ chữ",
                "Chọn cỡ chữ dễ nhìn", fontActions));
        panel.addView(UiFactory.vSpacer(ctx, 10));

        // Row: what opens by itself after the car starts
        LinearLayout autoActions = new LinearLayout(ctx);
        autoActions.setOrientation(LinearLayout.HORIZONTAL);
        addAutoChip(host, autoActions, "CarPlay", AutoProjection.CARPLAY);
        autoActions.addView(UiFactory.hSpacer(ctx, 8));
        addAutoChip(host, autoActions, "Android Auto", AutoProjection.ANDROID_AUTO);
        autoActions.addView(UiFactory.hSpacer(ctx, 8));
        addAutoChip(host, autoActions, "Tắt", AutoProjection.OFF);
        panel.addView(settingsRow(host, "Khi mở xe",
                host.state.autoProjection == AutoProjection.OFF ? "Ở lại Trang chủ" : "Ưu tiên vào", autoActions));
        panel.addView(UiFactory.vSpacer(ctx, 10));

        // Row 3: Home Layout
        panel.addView(settingsRow(host, "Sắp xếp Trang chủ",
                "Dẫn đường · Nghe nhạc · Tối giản",
                toggleChip(host, "Chỉnh sửa", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.HOME_EDITOR); }
                })));
        panel.addView(UiFactory.vSpacer(ctx, 10));

        // Row 4: App Drawer Ordering
        panel.addView(settingsRow(host, "Sắp xếp ứng dụng",
                host.state.getAppOrder().size() + " ứng dụng",
                toggleChip(host, "Tùy chỉnh", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.APP_ORDER_EDITOR); }
                })));
        panel.addView(UiFactory.vSpacer(ctx, 10));

        // Row 5: Phone Connection
        panel.addView(settingsRow(host, "Kết nối điện thoại",
                "Bluetooth · CarPlay · Android Auto",
                toggleChip(host, "Mở", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.PHONE_CONNECTION); }
                })));
        panel.addView(UiFactory.vSpacer(ctx, 10));

        // Row 6: version, the one detail worth reading out when asking for help
        panel.addView(settingsRow(host, "Phiên bản ScubyDrive", "Đọc số này khi cần hỗ trợ.",
                UiFactory.statusPill(ctx, host.caps.versionName(), 0, pal.cardElevated, pal.cardStroke,
                        pal.primary, pal.primary, rm.sp(14f), null)));
        panel.addView(UiFactory.vSpacer(ctx, 10));

        // Row 7: Reset local preferences
        panel.addView(settingsRow(host, "Đặt lại giao diện",
                "Đưa chữ, màu và hình nền về như ban đầu.",
                toggleChip(host, "Đặt lại", false, new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.resetAll(); }
                })));

        sv.addView(panel);
        root.addView(sv, rm.twoPane
                ? UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.48f)
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.MATCH_PARENT));
        return root;
    }

    public static View buildWallpaperPicker(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;
        final LauncherState.WallpaperId[] selection = new LauncherState.WallpaperId[]{host.state.wallpaperId};

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        final ImageView previewIv = UiFactory.backdropImage(ctx);
        previewIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        final WallpaperLoader previewLoader = new WallpaperLoader();
        previewLoader.loadInto(ctx, previewIv, selection[0], Math.min(800, rm.wallpaperMaxPx));

        final android.widget.TextView previewLabel = UiFactory.body(ctx,
                WallpaperLoader.labelFor(selection[0]) + " · Đang xem trước",
                rm.sp(14f), pal.textSecondary);

        final LinearLayout listCol = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 18);
        listCol.setPadding(pad, pad, pad, pad);

        final Runnable[] rebuildList = new Runnable[1];
        rebuildList[0] = new Runnable() {
            @Override
            public void run() {
                listCol.removeAllViews();
                LauncherState.WallpaperId[] ids = LauncherState.WallpaperId.values();
                for (int i = 0; i < ids.length; i++) {
                    if (i > 0) listCol.addView(UiFactory.vSpacer(ctx, 12));
                    final LauncherState.WallpaperId item = ids[i];
                    boolean active = (item == selection[0]);
                    LinearLayout row = UiFactory.clickableCard(ctx, pal, 20f, true, active,
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    selection[0] = item;
                                    previewLoader.loadInto(host.context, previewIv, item, Math.min(800, host.rm.wallpaperMaxPx));
                                    previewLabel.setText(WallpaperLoader.labelFor(item) + " · Đang xem trước");
                                    rebuildList[0].run();
                                }
                            });
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 12));

                    ImageView thumb = new ImageView(ctx);
                    thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    WallpaperLoader.loadDrawableAsync(ctx, thumb, WallpaperLoader.resIdFor(item), 320);
                    FrameLayout thumbWrap = new FrameLayout(ctx);
                    thumbWrap.setBackground(UiFactory.roundRect(ctx, pal.bgBoot, 0, 0f, 14f));
                    thumbWrap.setClipToOutline(true);
                    thumbWrap.addView(thumb, new FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
                    row.addView(thumbWrap, new LinearLayout.LayoutParams(UiFactory.dp(ctx, 112), UiFactory.dp(ctx, 74)));
                    row.addView(UiFactory.hSpacer(ctx, 14));

                    LinearLayout txt = new LinearLayout(ctx);
                    txt.setOrientation(LinearLayout.VERTICAL);
                    txt.addView(UiFactory.title(ctx, WallpaperLoader.labelFor(item), rm.sp(18f), pal.textPrimary, true));
                    txt.addView(UiFactory.vSpacer(ctx, 4));
                    String sub = item == host.state.wallpaperId ? "Đang áp dụng"
                            : (active ? "Đang chọn" : "Sẵn có");
                    txt.addView(UiFactory.body(ctx, sub, rm.sp(13f),
                            active ? pal.primary : pal.textSecondary));
                    row.addView(txt, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    listCol.addView(row);
                }
            }
        };
        rebuildList[0].run();

        if (rm.twoPane) {
            root.addView(listCol, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.9f));
            root.addView(UiFactory.hSpacer(ctx, rm.gapDp));
        } else {
            root.addView(listCol);
            root.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        }

        // Right preview card matching 09-v6.jpg
        LinearLayout previewCard = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        previewCard.setPadding(pad, pad, pad, pad);
        LinearLayout pHdr = new LinearLayout(ctx);
        pHdr.setOrientation(LinearLayout.HORIZONTAL);
        pHdr.setGravity(Gravity.CENTER_VERTICAL);
        pHdr.addView(UiFactory.title(ctx, "Xem trước hình nền", rm.sp(19f), pal.textPrimary, true),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        pHdr.addView(previewLabel);
        previewCard.addView(pHdr);
        previewCard.addView(UiFactory.vSpacer(ctx, 14));

        FrameLayout pFrame = new FrameLayout(ctx);
        pFrame.setBackground(UiFactory.roundRect(ctx, pal.bgBoot, pal.cardStroke, 1f, 20f));
        pFrame.setClipToOutline(true);
        pFrame.addView(previewIv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        int bMargin = UiFactory.dp(ctx, 14);
        badgeLp.setMargins(bMargin, bMargin, bMargin, bMargin);
        pFrame.addView(UiFactory.statusPill(ctx, "Hiển thị rõ chữ khi lái xe", 0,
                0xC8101617, 0x38FFFFFF, 0xFFF5F8F7, 0xFFF5F8F7, rm.sp(12.5f), null), badgeLp);
        previewCard.addView(pFrame, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, rm.twoPane ? 0 : UiFactory.dp(ctx, 180), rm.twoPane ? 1f : 0f));

        previewCard.addView(UiFactory.vSpacer(ctx, 14));
        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(UiFactory.pillButton(ctx, pal, rm, "Hủy", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.goBack(); }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 56), 1f));
        btns.addView(UiFactory.hSpacer(ctx, 12));
        btns.addView(UiFactory.pillButton(ctx, pal, rm, "Áp dụng", R.drawable.ic_check, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.actions.applyWallpaper(selection[0]);
                        host.actions.goBack();
                    }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 56), 1f));
        previewCard.addView(btns);

        root.addView(previewCard, rm.twoPane
                ? UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.3f)
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
        return root;
    }

    public static View buildHomeEditor(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        LinearLayout left = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 20);
        left.setPadding(pad, pad, pad, pad);
        LinearLayout options = new LinearLayout(ctx);
        options.setOrientation(LinearLayout.VERTICAL);
        options.addView(UiFactory.title(ctx, "Chọn kiểu Trang chủ", rm.sp(20f), pal.textPrimary, true));
        options.addView(UiFactory.vSpacer(ctx, 12));

        options.addView(presetOption(host, "Dẫn đường", LauncherState.HomePreset.NAVIGATION, R.drawable.ic_nav));
        options.addView(UiFactory.vSpacer(ctx, 8));
        options.addView(presetOption(host, "Nghe nhạc", LauncherState.HomePreset.MEDIA, R.drawable.ic_headphones));
        options.addView(UiFactory.vSpacer(ctx, 8));
        options.addView(presetOption(host, "Tối giản", LauncherState.HomePreset.MINIMAL, R.drawable.ic_layout));

        options.addView(UiFactory.vSpacer(ctx, 18));
        options.addView(UiFactory.title(ctx, "Hiện hoặc ẩn ô", rm.sp(18f), pal.textPrimary, true));
        options.addView(UiFactory.vSpacer(ctx, 10));

        options.addView(boolToggleRow(host, "Hàng ô phía dưới", host.state.showStatusStrip,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.showStatusStrip = !host.state.showStatusStrip;
                        host.actions.persistAndRerender();
                    }
                }));
        options.addView(UiFactory.vSpacer(ctx, 8));
        options.addView(boolToggleRow(host, "Áp suất lốp", host.state.showTpmsCard,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.showTpmsCard = !host.state.showTpmsCard;
                        host.actions.persistAndRerender();
                    }
                }));
        options.addView(UiFactory.vSpacer(ctx, 8));
        options.addView(boolToggleRow(host, "CarPlay / Android Auto", host.state.showProjectionCard,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.showProjectionCard = !host.state.showProjectionCard;
                        host.actions.persistAndRerender();
                    }
                }));

        if (rm.twoPane) {
            // Options scroll on short displays; "Đặt lại" / "Xong" below always stay visible.
            ScrollView optionScroll = new ScrollView(ctx);
            optionScroll.setScrollbarFadingEnabled(false);
            options.setPadding(0, 0, UiFactory.dp(ctx, 10), 0); // Keep the scrollbar off the pills.
            optionScroll.addView(options);
            left.addView(optionScroll, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            left.addView(options);
        }
        left.addView(UiFactory.vSpacer(ctx, 10));
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.addView(UiFactory.pillButton(ctx, pal, rm, "Đặt lại", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.resetAll(); }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 50), 1f));
        actions.addView(UiFactory.hSpacer(ctx, 10));
        actions.addView(UiFactory.pillButton(ctx, pal, rm, "Xong", R.drawable.ic_check, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.HOME); }
                }), UiFactory.weightCol(0, UiFactory.dp(ctx, 50), 1f));
        left.addView(actions);

        if (rm.twoPane) {
            root.addView(left, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.9f));
            root.addView(UiFactory.hSpacer(ctx, rm.gapDp));
        } else {
            root.addView(left);
            root.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        }

        // Right schematic layout preview matching 04-v6.jpg
        LinearLayout right = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        right.setPadding(pad, pad, pad, pad);
        LinearLayout rHdr = new LinearLayout(ctx);
        rHdr.setOrientation(LinearLayout.HORIZONTAL);
        rHdr.setGravity(Gravity.CENTER_VERTICAL);
        rHdr.addView(UiFactory.title(ctx, "Xem trước", rm.sp(20f), pal.textPrimary, true),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        rHdr.addView(UiFactory.statusPill(ctx, "Chỉ chỉnh khi xe đang đỗ", 0,
                pal.amberBg, pal.amberStroke, pal.amberText, pal.amberText, rm.sp(12.5f), null));
        right.addView(rHdr);
        right.addView(UiFactory.vSpacer(ctx, 16));

        LinearLayout wire = new LinearLayout(ctx);
        wire.setOrientation(LinearLayout.HORIZONTAL);
        if (host.state.homePreset == LauncherState.HomePreset.MEDIA) {
            wire.addView(wireBox(host, "Nhạc đang phát", "Cỡ lớn", true),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.38f));
            wire.addView(UiFactory.hSpacer(ctx, 12));
            LinearLayout stack = new LinearLayout(ctx);
            stack.setOrientation(LinearLayout.VERTICAL);
            stack.addView(wireBox(host, "Bản đồ", "Vừa", false),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            stack.addView(UiFactory.vSpacer(ctx, 12));
            stack.addView(wireBox(host, "Điện thoại", "Nhỏ", false),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            wire.addView(stack, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        } else if (host.state.homePreset == LauncherState.HomePreset.MINIMAL) {
            wire.addView(wireBox(host, "Đồng hồ lớn", "Ngày & giờ", true),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.96f));
            wire.addView(UiFactory.hSpacer(ctx, 12));
            LinearLayout stack = new LinearLayout(ctx);
            stack.setOrientation(LinearLayout.VERTICAL);
            stack.addView(wireBox(host, "Bản đồ", "Chạm để mở", false),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            stack.addView(UiFactory.vSpacer(ctx, 10));
            stack.addView(wireBox(host, "Âm thanh", "Chạm để mở", false),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            stack.addView(UiFactory.vSpacer(ctx, 10));
            stack.addView(wireBox(host, "Điện thoại", "Chạm để mở", false),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            wire.addView(stack, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.38f));
        } else {
            wire.addView(wireBox(host, "Bản đồ", "Cỡ lớn", true),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.38f));
            wire.addView(UiFactory.hSpacer(ctx, 12));
            LinearLayout stack = new LinearLayout(ctx);
            stack.setOrientation(LinearLayout.VERTICAL);
            stack.addView(wireBox(host, "Nhạc đang phát", "Vừa", false),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.2f));
            stack.addView(UiFactory.vSpacer(ctx, 12));
            stack.addView(wireBox(host, "Điện thoại", "Nhỏ", false),
                    new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 0.8f));
            wire.addView(stack, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        }
        right.addView(wire, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        right.addView(UiFactory.vSpacer(ctx, 12));
        right.addView(wireBox(host,
                "Hàng ô phía dưới (" + (host.state.showStatusStrip ? "Đang bật" : "Đã ẩn") + ")",
                "Bluetooth" + (host.state.showProjectionCard ? " · CarPlay" : "")
                        + (host.state.showTpmsCard ? " · Áp suất lốp" : ""),
                host.state.showStatusStrip),
                new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 72)));

        root.addView(right, rm.twoPane
                ? UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.4f)
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        UiFactory.dp(ctx, 260)));
        return root;
    }

    public static View buildAppOrderEditor(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout card = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, 20);
        card.setPadding(pad, pad, pad, pad);

        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(UiFactory.title(ctx, "Sắp xếp ứng dụng", rm.sp(21f), pal.textPrimary, true),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(UiFactory.pillButton(ctx, pal, rm, "Mặc định", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.setAppOrderCsv(null);
                        host.actions.persistAndRerender();
                    }
                }));
        hdr.addView(UiFactory.hSpacer(ctx, 10));
        hdr.addView(UiFactory.pillButton(ctx, pal, rm, "Xong", R.drawable.ic_check, true,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.goBack(); }
                }));
        card.addView(hdr);
        card.addView(UiFactory.vSpacer(ctx, 12));

        ScrollView sv = new ScrollView(ctx);
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        List<String> order = host.state.getAppOrder();
        for (int i = 0; i < order.size(); i++) {
            if (i > 0) list.addView(UiFactory.vSpacer(ctx, 8));
            final int idx = i;
            String id = order.get(i);
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 18f));
            row.setPadding(UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 10));
            row.addView(UiFactory.title(ctx, (i + 1) + ". " + AppsScreen.titleForSlot(id),
                    rm.sp(17f), pal.textPrimary, true),
                    UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            if (i > 0) {
                row.addView(toggleChip(host, "Lên", false, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.moveApp(idx, idx - 1);
                        host.actions.persistAndRerender();
                    }
                }));
                row.addView(UiFactory.hSpacer(ctx, 8));
            }
            if (i < order.size() - 1) {
                row.addView(toggleChip(host, "Xuống", false, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.moveApp(idx, idx + 1);
                        host.actions.persistAndRerender();
                    }
                }));
            }
            list.addView(row);
        }
        sv.addView(list);
        card.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return card;
    }

    private static View wireBox(ScreenHost host, String title, String badge, boolean highlight) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(UiFactory.roundRect(ctx, pal.cardElevated,
                highlight ? pal.cardStrokeActive : pal.cardStroke, highlight ? 1.5f : 1f, 18f));
        box.setPadding(UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 10));
        box.addView(UiFactory.title(ctx, title, host.rm.sp(17f), pal.textPrimary, true));
        box.addView(UiFactory.vSpacer(ctx, 4));
        box.addView(UiFactory.body(ctx, badge, host.rm.sp(12.5f),
                highlight ? pal.primary : pal.textSecondary));
        return box;
    }

    private static View presetOption(final ScreenHost host, String label,
                                     final LauncherState.HomePreset preset, int iconRes) {
        boolean active = host.state.homePreset == preset;
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout pill = new LinearLayout(ctx);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        int bg = active ? pal.primary : pal.cardElevated;
        int fg = active ? pal.onPrimary : pal.textPrimary;
        pill.setBackground(UiFactory.rippleRoundRect(ctx, bg, active ? 0 : pal.cardStroke,
                active ? 0f : 1f, 999f, pal.rippleColor));
        pill.setPadding(UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 12));
        pill.setMinimumHeight(UiFactory.dp(ctx, 50));
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.actions.applyPreset(preset); }
        });
        pill.addView(UiFactory.title(ctx, label, host.rm.sp(16f), fg, active),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        pill.addView(UiFactory.icon(ctx, active ? R.drawable.ic_check : iconRes, 20, fg));
        return pill;
    }

    private static View boolToggleRow(ScreenHost host, String label, boolean on, View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout row = UiFactory.clickableCard(ctx, pal, 18f, true, on, onClick);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 12), UiFactory.dp(ctx, 10));
        row.setMinimumHeight(UiFactory.dp(ctx, 48));
        row.addView(UiFactory.body(ctx, label, host.rm.sp(14.5f), pal.textPrimary),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(UiFactory.statusPill(ctx, on ? "Đang bật" : "Đã ẩn", 0,
                on ? pal.primaryContainer : pal.cardSurface, 0,
                on ? pal.onPrimaryContainer : pal.textMuted,
                on ? pal.onPrimaryContainer : pal.textMuted, host.rm.sp(12.5f), null));
        return row;
    }

    private static View sideItem(ScreenHost host, String label, int iconRes,
                                 boolean active, View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout item = new LinearLayout(ctx);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        int bg = active ? pal.primary : pal.cardElevated;
        int fg = active ? pal.onPrimary : pal.textPrimary;
        item.setBackground(UiFactory.rippleRoundRect(ctx, bg, active ? 0 : pal.cardStroke,
                active ? 0f : 1f, 999f, pal.rippleColor));
        int padV = UiFactory.dp(ctx, host.rm.compactHeight ? 4 : 12);
        item.setPadding(UiFactory.dp(ctx, 18), padV, UiFactory.dp(ctx, 18), padV);
        item.setMinimumHeight(UiFactory.dp(ctx, host.rm.compactHeight ? 46 : host.rm.minTouchTargetDp));
        item.setClickable(true);
        item.setFocusable(true);
        item.setOnClickListener(onClick);
        item.addView(UiFactory.icon(ctx, iconRes, 20, fg));
        item.addView(UiFactory.hSpacer(ctx, 12));
        item.addView(UiFactory.singleLine(UiFactory.title(ctx, label, host.rm.sp(15.5f), fg, active)),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (active) {
            item.addView(UiFactory.icon(ctx, R.drawable.ic_chevron, 18, fg));
        }
        return item;
    }

    private static View settingsRow(ScreenHost host, String title, String subtitle, View trailing) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 20f));
        row.setPadding(UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 14));
        LinearLayout txt = new LinearLayout(ctx);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(UiFactory.title(ctx, title, host.rm.sp(18f), pal.textPrimary, true));
        txt.addView(UiFactory.vSpacer(ctx, 4));
        txt.addView(UiFactory.body(ctx, subtitle, host.rm.sp(13f), pal.textSecondary));
        row.addView(txt, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(UiFactory.hSpacer(ctx, 12));
        row.addView(trailing);
        return row;
    }

    private static View toggleChip(ScreenHost host, String label, boolean selected, View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout chip = new LinearLayout(ctx);
        chip.setGravity(Gravity.CENTER);
        int bg = selected ? pal.primary : pal.cardSurface;
        int fg = selected ? pal.onPrimary : pal.textPrimary;
        chip.setBackground(UiFactory.rippleRoundRect(ctx, bg, selected ? 0 : pal.cardStroke,
                selected ? 0f : 1f, 999f, pal.rippleColor));
        chip.setPadding(UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 9), UiFactory.dp(ctx, 16), UiFactory.dp(ctx, 9));
        chip.setMinimumHeight(UiFactory.dp(ctx, 48));
        chip.setMinimumWidth(UiFactory.dp(ctx, 56));
        chip.setClickable(true);
        chip.setFocusable(true);
        chip.setOnClickListener(onClick);
        chip.addView(UiFactory.singleLine(UiFactory.title(ctx, label, host.rm.sp(14f), fg, selected)));
        return chip;
    }

    private static void addAutoChip(final ScreenHost host, LinearLayout row, String label,
                                    final AutoProjection choice) {
        row.addView(toggleChip(host, label, host.state.autoProjection == choice, new View.OnClickListener() {
            @Override public void onClick(View v) { host.actions.applyAutoProjection(choice); }
        }));
    }
}
