package com.scubydrive.launcher.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.scubydrive.launcher.model.ResponsiveMetrics;

/** Factory helpers for native Material 3 automotive widgets (zero third-party dependencies). */
public final class UiFactory {
    private static Typeface sansMedium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static Typeface sansRegular = Typeface.create("sans-serif", Typeface.NORMAL);
    private static Typeface sansBold = Typeface.create("sans-serif", Typeface.BOLD);
    private static boolean fontsInitialized = false;

    private UiFactory() {}

    public static void initFonts(Context ctx) {
        if (fontsInitialized || ctx == null) return;
        fontsInitialized = true;
        try {
            sansRegular = Typeface.createFromAsset(ctx.getAssets(), "fonts/GoogleSans-Regular.ttf");
        } catch (RuntimeException ignored) { /* fallback to system sans-serif */ }
        try {
            sansMedium = Typeface.createFromAsset(ctx.getAssets(), "fonts/GoogleSans-Medium.ttf");
        } catch (RuntimeException ignored) { /* fallback to system sans-serif-medium */ }
        try {
            sansBold = Typeface.createFromAsset(ctx.getAssets(), "fonts/GoogleSans-Bold.ttf");
        } catch (RuntimeException ignored) { /* fallback to system sans-serif bold */ }
    }

    public static int dp(Context ctx, float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable roundRect(Context ctx, int fillColor, int strokeColor,
                                             float strokeDp, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeDp > 0f && strokeColor != 0) {
            gd.setStroke(Math.max(1, dp(ctx, strokeDp)), strokeColor);
        }
        return gd;
    }

    public static Drawable rippleRoundRect(Context ctx, int fillColor, int strokeColor,
                                           float strokeDp, float radiusDp, int rippleColor) {
        GradientDrawable content = roundRect(ctx, fillColor, strokeColor, strokeDp, radiusDp);
        GradientDrawable mask = roundRect(ctx, 0xFFFFFFFF, 0, 0f, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    public static LinearLayout card(Context ctx, ThemePalette pal, float radiusDp, boolean elevated) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(roundRect(ctx,
                elevated ? pal.cardElevated : pal.cardSurface,
                pal.cardStroke, 1f, radiusDp));
        return ll;
    }

    public static LinearLayout clickableCard(Context ctx, ThemePalette pal, float radiusDp,
                                             boolean elevated, boolean activeBorder,
                                             View.OnClickListener onClick) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        int fill = elevated ? pal.cardElevated : pal.cardSurface;
        int stroke = activeBorder ? pal.cardStrokeActive : pal.cardStroke;
        ll.setBackground(rippleRoundRect(ctx, fill, stroke, activeBorder ? 1.5f : 1f, radiusDp, pal.rippleColor));
        ll.setClickable(true);
        ll.setFocusable(true);
        ll.setOnClickListener(onClick);
        return ll;
    }

    public static TextView title(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(bold ? sansBold : sansMedium);
        tv.setIncludeFontPadding(false);
        return tv;
    }

    public static TextView body(Context ctx, String text, float sp, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        tv.setTypeface(sansRegular);
        tv.setIncludeFontPadding(false);
        return tv;
    }

    public static TextView singleLine(TextView tv) {
        tv.setMaxLines(1);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        return tv;
    }

    public static ImageView icon(Context ctx, int resId, int sizeDp, int tintColor) {
        ImageView iv = new ImageView(ctx);
        iv.setImageResource(resId);
        iv.setColorFilter(tintColor);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, sizeDp), dp(ctx, sizeDp));
        iv.setLayoutParams(lp);
        return iv;
    }

    public static LinearLayout iconCircle(Context ctx, int resId, int circleDp, int iconDp,
                                          int bgColor, int tintColor) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(bgColor);
        wrap.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, circleDp), dp(ctx, circleDp));
        wrap.setLayoutParams(lp);
        wrap.addView(icon(ctx, resId, iconDp, tintColor));
        return wrap;
    }

    public static LinearLayout pillButton(Context ctx, ThemePalette pal, ResponsiveMetrics rm,
                                          String label, int iconRes, boolean primary,
                                          View.OnClickListener onClick) {
        LinearLayout btn = new LinearLayout(ctx);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        int bgColor = primary ? pal.primary : pal.cardElevated;
        int fgColor = primary ? pal.onPrimary : pal.textPrimary;
        int stroke = primary ? 0 : pal.cardStroke;
        btn.setBackground(rippleRoundRect(ctx, bgColor, stroke, primary ? 0f : 1f, 999f, pal.rippleColor));
        int hPad = dp(ctx, primary ? 20 : 16);
        int vPad = dp(ctx, 10);
        btn.setPadding(hPad, vPad, hPad, vPad);
        btn.setMinimumHeight(dp(ctx, rm.minTouchTargetDp));
        btn.setMinimumWidth(dp(ctx, rm.minTouchTargetDp));
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setContentDescription(label);
        btn.setOnClickListener(onClick);
        if (iconRes != 0) {
            ImageView iv = icon(ctx, iconRes, 20, fgColor);
            LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            ilp.rightMargin = dp(ctx, 8);
            btn.addView(iv);
        }
        TextView tv = singleLine(title(ctx, label, rm.sp(15.5f), fgColor, primary));
        btn.addView(tv);
        return btn;
    }

    public static LinearLayout statusPill(Context ctx, String label, int iconRes,
                                          int bgColor, int strokeColor, int fgColor,
                                          int iconTint, float sp, View.OnClickListener onClick) {
        LinearLayout pill = new LinearLayout(ctx);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(onClick != null
                ? rippleRoundRect(ctx, bgColor, strokeColor, 1f, 999f, 0x2A7DC8B4)
                : roundRect(ctx, bgColor, strokeColor, 1f, 999f));
        pill.setPadding(dp(ctx, 14), dp(ctx, 7), dp(ctx, 14), dp(ctx, 7));
        pill.setMinimumHeight(dp(ctx, 40));
        if (onClick != null) {
            pill.setClickable(true);
            pill.setFocusable(true);
            pill.setOnClickListener(onClick);
            pill.setContentDescription(label);
        }
        if (iconRes != 0) {
            ImageView iv = icon(ctx, iconRes, 17, iconTint);
            LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            ilp.rightMargin = dp(ctx, 7);
            pill.addView(iv);
        }
        pill.addView(singleLine(title(ctx, label, sp, fgColor, false)));
        return pill;
    }

    public static View hSpacer(Context ctx, int widthDp) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(ctx, widthDp), 1));
        return v;
    }

    public static View vSpacer(Context ctx, int heightDp) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(ctx, heightDp)));
        return v;
    }

    public static LinearLayout.LayoutParams weightCol(int widthDp, int heightPx, float weight) {
        return new LinearLayout.LayoutParams(widthDp, heightPx, weight);
    }
}
