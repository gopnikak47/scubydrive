package com.scubydrive.launcher.ui.screens;

import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.LauncherState;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.ui.AudioArtView;
import com.scubydrive.launcher.ui.ScreenHost;
import com.scubydrive.launcher.ui.ThemePalette;
import com.scubydrive.launcher.ui.UiFactory;

/**
 * Native V8 Audio Player (ref: 13-v6.jpg) & Audio Sources (ref: 14-v6.jpg).
 * Uses AudioManager standard media key events only — zero fabricated songs or covers.
 */
public final class AudioScreen {
    private AudioScreen() {}

    public static View buildPlayer(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        // Left artwork card (original acoustic canvas, zero copyrighted cover art)
        LinearLayout artCard = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int artPad = UiFactory.dp(ctx, 22);
        artCard.setPadding(artPad, artPad, artPad, artPad);
        artCard.setGravity(Gravity.CENTER);
        View artView = host.track != null && host.track.cover != null
                ? UiFactory.coverImage(ctx, host.track.cover, 22f) : new AudioArtView(ctx, pal.dark, 22f);
        artCard.addView(artView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                rm.twoPane ? LinearLayout.LayoutParams.MATCH_PARENT : UiFactory.dp(ctx, 180)));

        if (rm.twoPane) {
            root.addView(artCard, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.9f));
            root.addView(UiFactory.hSpacer(ctx, rm.gapDp));
        } else {
            root.addView(artCard, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, UiFactory.dp(ctx, 220)));
            root.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        }

        // Right playback card
        LinearLayout right = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        int pad = UiFactory.dp(ctx, rm.compactHeight ? 14 : 26);
        right.setPadding(pad, pad, pad, pad);

        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        boolean active = host.isPlaying();
        topRow.addView(UiFactory.title(ctx, active ? "Đang phát" : "Chưa phát nhạc",
                rm.sp(15.5f), active ? pal.primary : pal.textSecondary, true));
        topRow.addView(UiFactory.hSpacer(ctx, 10));
        // The large title below repeats the source, so narrow displays drop the pill.
        if (rm.widthDp >= 1000) topRow.addView(UiFactory.statusPill(ctx, HomeScreen.audioSourceLabel(host.state.preferredAudioId),
                R.drawable.ic_music, pal.cardElevated, pal.cardStroke,
                pal.textPrimary, pal.primary, rm.sp(12.5f), null));
        topRow.addView(new View(ctx), UiFactory.weightCol(0, 1, 1f));
        topRow.addView(UiFactory.pillButton(ctx, pal, rm, "Chọn nguồn nhạc", R.drawable.ic_music, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.AUDIO_SOURCES); }
                }));
        right.addView(topRow);

        View topFlex = new View(ctx);
        right.addView(topFlex, new LinearLayout.LayoutParams(1, 0, 0.8f));

        TextView song = UiFactory.title(ctx, host.track != null ? host.track.title
                : HomeScreen.audioSourceLabel(host.state.preferredAudioId), rm.sp(host.track != null ? 30f : 38f), pal.textPrimary, true);
        song.setMaxLines(2);
        song.setEllipsize(TextUtils.TruncateAt.END);
        right.addView(song);
        right.addView(UiFactory.vSpacer(ctx, 8));
        right.addView(UiFactory.body(ctx,
                host.track != null ? host.track.artist
                        : active ? "Đang có nhạc" : "Bấm Mở ứng dụng để chọn bài hát.",
                rm.sp(16f), pal.textSecondary));

        right.addView(UiFactory.vSpacer(ctx, rm.compactHeight ? 10 : 26));

        // Centered Prev / Large Mint Play-Pause / Next buttons matching 13-v6.jpg
        LinearLayout transport = new LinearLayout(ctx);
        transport.setOrientation(LinearLayout.HORIZONTAL);
        transport.setGravity(Gravity.CENTER);
        transport.addView(circleTransportBtn(host, R.drawable.ic_prev, 68, false, KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Bài trước"));
        transport.addView(UiFactory.hSpacer(ctx, 24));
        transport.addView(circleTransportBtn(host, active ? R.drawable.ic_pause : R.drawable.ic_play,
                88, true, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, active ? "Tạm dừng" : "Phát"));
        transport.addView(UiFactory.hSpacer(ctx, 24));
        transport.addView(circleTransportBtn(host, R.drawable.ic_next, 68, false, KeyEvent.KEYCODE_MEDIA_NEXT, "Bài tiếp"));
        right.addView(transport);

        right.addView(UiFactory.vSpacer(ctx, 12));
        View botFlex = new View(ctx);
        right.addView(botFlex, new LinearLayout.LayoutParams(1, 0, 1f));

        // Bottom info bar matching 13-v6.jpg footer strip
        LinearLayout footer = new LinearLayout(ctx);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setBackground(UiFactory.roundRect(ctx, pal.cardElevated, pal.cardStroke, 1f, 18f));
        footer.setPadding(UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 14), UiFactory.dp(ctx, 18), UiFactory.dp(ctx, 14));
        footer.addView(UiFactory.icon(ctx, R.drawable.ic_headphones, 20, pal.primary));
        footer.addView(UiFactory.hSpacer(ctx, 12));
        footer.addView(UiFactory.body(ctx,
                "Muốn chọn bài khác?",
                rm.sp(13.5f), pal.textSecondary),
                UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        footer.addView(UiFactory.pillButton(ctx, pal, rm, "Mở ứng dụng", R.drawable.ic_external, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.launchPreferredAudio(); }
                }));
        right.addView(footer);

        root.addView(right, rm.twoPane
                ? UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.35f)
                : new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
        return root;
    }

    public static View buildSources(final ScreenHost host) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row1 = new LinearLayout(ctx);
        row1.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        View spotify = sourceCard(host, "Spotify",
                host.caps.spotifyInstalled ? "Nghe nhạc" : "Chưa cài đặt",
                "Mở Spotify", R.drawable.ic_graphic_eq, pal.dark ? 0xFF1DB954 : 0xFF14853C,
                "spotify".equals(host.state.preferredAudioId),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.setPreferredAudioId("spotify");
                        host.actions.persistAndRerender();
                        host.actions.launchSpotify();
                    }
                });
        View ytMusic = sourceCard(host, "YouTube Music",
                host.caps.youtubeMusicInstalled ? "Nghe nhạc" : "Chưa cài đặt",
                "Mở YouTube Music", R.drawable.ic_play_circle, 0xFFE53935,
                "youtube_music".equals(host.state.preferredAudioId),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.setPreferredAudioId("youtube_music");
                        host.actions.persistAndRerender();
                        host.actions.launchYouTubeMusic();
                    }
                });
        addPair(ctx, rm, row1, spotify, ytMusic);

        LinearLayout row2 = new LinearLayout(ctx);
        row2.setOrientation(rm.twoPane ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        View bt = sourceCard(host, "Bluetooth",
                host.caps.hasBluetoothFeature ? "Nghe nhạc từ điện thoại" : "Xe không có Bluetooth",
                "Mở Bluetooth", R.drawable.ic_bluetooth, pal.primary, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.BLUETOOTH); }
                });
        View local = sourceCard(host, "Nhạc trong máy",
                host.caps.hasMusicCategoryIntent ? "Nhạc trong máy hoặc USB" : "Chưa có ứng dụng nghe nhạc",
                "Mở nhạc trong máy", R.drawable.ic_usb, pal.audioIconTint,
                "local_audio".equals(host.state.preferredAudioId),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.state.setPreferredAudioId("local_audio");
                        host.actions.persistAndRerender();
                        host.actions.launchLocalMusic();
                    }
                });
        addPair(ctx, rm, row2, bt, local);

        LinearLayout gridContent = new LinearLayout(ctx);
        gridContent.setOrientation(LinearLayout.VERTICAL);
        gridContent.addView(row1, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        gridContent.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        gridContent.addView(row2, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (!rm.twoPane) {
            ScrollView sv = new ScrollView(ctx);
            sv.setFillViewport(true);
            sv.addView(gridContent);
            root.addView(sv, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            root.addView(gridContent, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        }

        root.addView(UiFactory.vSpacer(ctx, rm.gapDp));
        LinearLayout bottomBar = UiFactory.card(ctx, pal, 22f, false);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setPadding(UiFactory.dp(ctx, 20), UiFactory.dp(ctx, rm.compactHeight ? 6 : 14),
                UiFactory.dp(ctx, 20), UiFactory.dp(ctx, rm.compactHeight ? 6 : 14));
        bottomBar.addView(UiFactory.icon(ctx, R.drawable.ic_music, 22, pal.primary));
        bottomBar.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout info = new LinearLayout(ctx);
        info.setOrientation(LinearLayout.VERTICAL);
        info.addView(UiFactory.title(ctx, "Đang nghe gì?", rm.sp(17f), pal.textPrimary, true));
        info.addView(UiFactory.body(ctx, "Xem bài đang phát, chuyển bài hoặc tạm dừng.", rm.sp(13f), pal.textSecondary));
        bottomBar.addView(info, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bottomBar.addView(UiFactory.pillButton(ctx, pal, rm, "Xem bài đang phát", 0, false,
                new View.OnClickListener() {
                    @Override public void onClick(View v) { host.actions.navigate(LauncherState.Screen.AUDIO_PLAYER); }
                }));
        root.addView(bottomBar);
        return root;
    }

    private static void addPair(Context ctx, ResponsiveMetrics rm, LinearLayout row, View first, View second) {
        if (rm.twoPane) {
            row.addView(first, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            row.addView(UiFactory.hSpacer(ctx, rm.gapDp));
            row.addView(second, UiFactory.weightCol(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        } else {
            row.addView(first);
            row.addView(UiFactory.vSpacer(ctx, rm.gapDp));
            row.addView(second);
        }
    }

    private static View sourceCard(ScreenHost host, String title, String subtitle, String btnLabel,
                                   int iconRes, int iconColor, boolean selected,
                                   View.OnClickListener onClick) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        ResponsiveMetrics rm = host.rm;

        LinearLayout card = UiFactory.card(ctx, pal, rm.cardRadiusDp, false);
        if (selected) {
            card.setBackground(UiFactory.roundRect(ctx, pal.cardSurface, pal.cardStrokeActive, 1.5f, rm.cardRadiusDp));
        }
        int pad = UiFactory.dp(ctx, rm.compactHeight ? 12 : 22);
        card.setPadding(pad, pad, pad, pad);

        LinearLayout hdr = new LinearLayout(ctx);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(UiFactory.iconCircle(ctx, iconRes, rm.compactHeight ? 40 : 50, rm.compactHeight ? 20 : 24,
                pal.dark ? 0xFF283130 : 0xFFE0ECE9, iconColor));
        hdr.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout txt = new LinearLayout(ctx);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(UiFactory.title(ctx, title, rm.sp(22f), pal.textPrimary, true));
        txt.addView(UiFactory.vSpacer(ctx, 4));
        txt.addView(UiFactory.body(ctx, subtitle, rm.sp(13.5f), pal.textSecondary));
        hdr.addView(txt, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(hdr);

        card.addView(new View(ctx), new LinearLayout.LayoutParams(1, 0, 1f));
        card.addView(UiFactory.vSpacer(ctx, rm.compactHeight ? 6 : 14));
        card.addView(UiFactory.pillButton(ctx, pal, rm, btnLabel, 0, selected, onClick));
        return card;
    }

    private static View circleTransportBtn(final ScreenHost host, int iconRes, int sizeDp,
                                           boolean primary, final int keyCode, String desc) {
        Context ctx = host.context;
        ThemePalette pal = host.pal;
        LinearLayout btn = new LinearLayout(ctx);
        btn.setGravity(Gravity.CENTER);
        int bg = primary ? pal.primary : pal.cardElevated;
        int fg = primary ? pal.onPrimary : pal.textPrimary;
        int stroke = primary ? 0 : pal.cardStroke;
        btn.setBackground(UiFactory.rippleRoundRect(ctx, bg, stroke, primary ? 0f : 1f, 999f, pal.rippleColor));
        btn.setLayoutParams(new LinearLayout.LayoutParams(UiFactory.dp(ctx, sizeDp), UiFactory.dp(ctx, sizeDp)));
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setContentDescription(desc);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.actions.sendMediaKey(keyCode); }
        });
        btn.addView(UiFactory.icon(ctx, iconRes, primary ? 38 : 26, fg));
        return btn;
    }
}
