package com.scubydrive.launcher.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.scubydrive.launcher.R;
import com.scubydrive.launcher.model.ResponsiveMetrics;
import com.scubydrive.launcher.platform.PhoneCalls;

/** Incoming or running call. It gets its own row above the dock, below the head unit's own call box. */
public final class CallPill {
    private static final int ANSWER = 0xFF1E8E4E;
    private static final int HANG_UP = 0xFFD03A34;
    private static final int ON_COLOR = 0xFFFFFFFF;

    private CallPill() {}

    /** Phone name is empty unless exactly one phone is connected. */
    public static View build(Context ctx, ThemePalette pal, ResponsiveMetrics rm, PhoneCalls calls, String phoneName,
                             View.OnClickListener onAnswer, View.OnClickListener onHangUp) {
        return build(ctx, pal, rm, calls, phoneName, "", onAnswer, onHangUp, null);
    }

    /** Detail replaces the plain state; the extra button is left out when null. */
    public static View build(Context ctx, ThemePalette pal, ResponsiveMetrics rm, PhoneCalls calls, String phoneName,
                             String stateDetail, View.OnClickListener onAnswer, View.OnClickListener onHangUp,
                             View extra) {
        boolean ringing = calls.state() == PhoneCalls.State.RINGING;
        String state = !stateDetail.isEmpty() ? stateDetail : ringing ? "Cuộc gọi đến" : "Đang gọi";
        boolean known = !calls.number.isEmpty();

        LinearLayout pill = new LinearLayout(ctx);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(UiFactory.roundRect(ctx, surface(pal),
                ringing ? ANSWER : pal.cardStroke, 2f, 999f));
        int pad = UiFactory.dp(ctx, 7);
        pill.setPadding(pad, pad, pad, pad);

        pill.addView(UiFactory.iconCircle(ctx, R.drawable.ic_phone, 46, 24, pal.phoneCircleBg, pal.phoneIconTint));
        pill.addView(UiFactory.hSpacer(ctx, 14));
        LinearLayout text = new LinearLayout(ctx);
        text.setOrientation(LinearLayout.VERTICAL);
        text.addView(UiFactory.singleLine(
                UiFactory.title(ctx, known ? calls.number : state, rm.sp(23f), pal.textPrimary, true)));
        String detail = !calls.canControl() ? "Nghe bằng điện thoại hoặc nút trên vô lăng"
                : known ? state : phoneName;
        if (!detail.isEmpty()) {
            text.addView(UiFactory.singleLine(UiFactory.body(ctx, detail, rm.sp(15.5f), pal.textSecondary)));
        }
        pill.addView(text, UiFactory.weightCol(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (extra != null) {
            pill.addView(UiFactory.hSpacer(ctx, 14));
            pill.addView(extra);
        }
        if (calls.canControl()) {
            // Narrow screens keep the caller readable by showing the buttons as icons.
            boolean labels = rm.widthDp >= 600;
            pill.addView(UiFactory.hSpacer(ctx, 14));
            pill.addView(button(ctx, rm, ringing ? "Từ chối" : "Kết thúc", labels, HANG_UP, true, onHangUp));
            if (ringing) {
                pill.addView(UiFactory.hSpacer(ctx, 14));
                pill.addView(button(ctx, rm, "Nghe", labels, ANSWER, false, onAnswer));
            }
        }
        return pill;
    }

    public static int surface(ThemePalette pal) {
        return pal.dark ? 0xFF1C2628 : 0xFFFFFFFF;
    }

    public static View iconButton(Context ctx, ThemePalette pal, int iconRes, String label,
                                  View.OnClickListener onClick) {
        LinearLayout button = new LinearLayout(ctx);
        button.setGravity(Gravity.CENTER);
        button.setBackground(UiFactory.rippleRoundRect(ctx, pal.btCircleBg, 0, 0f, 999f, pal.rippleColor));
        button.setMinimumHeight(UiFactory.dp(ctx, 50));
        button.setMinimumWidth(UiFactory.dp(ctx, 50));
        button.setContentDescription(label);
        button.setOnClickListener(onClick);
        button.addView(UiFactory.icon(ctx, iconRes, 24, pal.textPrimary));
        return button;
    }

    private static View button(Context ctx, ResponsiveMetrics rm, String label, boolean showLabel, int color,
                               boolean hangUp, View.OnClickListener onClick) {
        LinearLayout button = new LinearLayout(ctx);
        button.setGravity(Gravity.CENTER);
        button.setBackground(UiFactory.rippleRoundRect(ctx, color, 0, 0f, 999f, 0x40FFFFFF));
        int padH = UiFactory.dp(ctx, showLabel ? 20 : 15);
        button.setPadding(padH, 0, padH, 0);
        button.setMinimumHeight(UiFactory.dp(ctx, 50));
        button.setMinimumWidth(UiFactory.dp(ctx, 50));
        button.setClickable(true);
        button.setFocusable(true);
        button.setContentDescription(label);
        button.setOnClickListener(onClick);
        ImageView icon = UiFactory.icon(ctx, R.drawable.ic_phone, 24, ON_COLOR);
        if (hangUp) icon.setRotation(135f);
        button.addView(icon);
        if (showLabel) {
            button.addView(UiFactory.hSpacer(ctx, 8));
            TextView text = UiFactory.title(ctx, label, rm.sp(18f), ON_COLOR, true);
            text.setMaxLines(1);
            button.addView(text);
        }
        return button;
    }
}
