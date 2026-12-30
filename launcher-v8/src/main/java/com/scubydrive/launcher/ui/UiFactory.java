package com.scubydrive.launcher.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;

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
        return clickableCardWithFill(ctx, pal, elevated ? pal.cardElevated : pal.cardSurface,
                radiusDp, activeBorder, onClick);
    }

    public static LinearLayout clickableCardSubtle(Context ctx, ThemePalette pal, float radiusDp,
                                                   View.OnClickListener onClick) {
        return clickableCardWithFill(ctx, pal, pal.cardSurfaceSubtle, radiusDp, false, onClick);
    }

    private static LinearLayout clickableCardWithFill(Context ctx, ThemePalette pal, int fill,
                                                      float radiusDp, boolean activeBorder,
                                                      View.OnClickListener onClick) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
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
        tv.setLetterSpacing(sp >= 40f ? -0.035f : (sp >= 26f ? -0.028f : (sp >= 18f ? -0.018f : -0.012f)));
        tv.setLineSpacing(0f, 0.96f);
        return tv;
    }

    public static TextView body(Context ctx, String text, float sp, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        // Secondary text must stay readable at arm's length on a head unit.
        float readable = sp < 18f ? Math.max(13f, sp * 1.12f) : sp;
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, readable);
        tv.setTextColor(color);
        tv.setTypeface(sansRegular);
        tv.setIncludeFontPadding(false);
        tv.setLetterSpacing(-0.012f);
        tv.setLineSpacing(0f, 1.02f);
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

    /** Optional logo the builder placed in assets/brand; null keeps the neutral icon. */
    public static ImageView brandLogo(Context ctx, String name, int sizeDp) {
        int px = dp(ctx, sizeDp);
        Bitmap logo;
        try (InputStream in = ctx.getAssets().open("brand/" + name + ".png")) {
            logo = BitmapFactory.decodeStream(in);
        } catch (IOException ex) {
            return null;
        }
        if (logo == null) return null;
        int longest = Math.max(logo.getWidth(), logo.getHeight());
        ImageView iv = new ImageView(ctx);
        iv.setImageBitmap(Bitmap.createScaledBitmap(logo, Math.max(1, logo.getWidth() * px / longest),
                Math.max(1, logo.getHeight() * px / longest), true));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return iv;
    }

    /** Album cover, cropped to its box with rounded corners. */
    public static ImageView coverImage(Context ctx, Bitmap cover, float radiusDp) {
        final int radius = dp(ctx, radiusDp);
        ImageView iv = new ImageView(ctx);
        iv.setImageBitmap(cover);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        iv.setClipToOutline(true);
        return iv;
    }

    /** Image that fills its slot but never dictates height, so large bitmaps cannot stretch a scrolling screen. */
    public static ImageView backdropImage(Context ctx) {
        return new ImageView(ctx) {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec) {
                if (View.MeasureSpec.getMode(heightSpec) == View.MeasureSpec.UNSPECIFIED) {
                    setMeasuredDimension(View.MeasureSpec.getSize(widthSpec), 0);
                } else {
                    super.onMeasure(widthSpec, heightSpec);
                }
            }
        };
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
        return pillButton(ctx, pal, rm, label, iconRes, primary, 15.5f, onClick);
    }

    public static LinearLayout pillButton(Context ctx, ThemePalette pal, ResponsiveMetrics rm,
                                          String label, int iconRes, boolean primary,
                                          float labelBaseSp, View.OnClickListener onClick) {
        LinearLayout btn = new LinearLayout(ctx);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        int bgColor = primary ? pal.primary : pal.cardElevated;
        int fgColor = primary ? pal.onPrimary : pal.textPrimary;
        int stroke = primary ? 0 : pal.cardStroke;
        btn.setBackground(rippleRoundRect(ctx, bgColor, stroke, primary ? 0f : 1f, 999f, pal.rippleColor));
        int hPad = dp(ctx, primary ? (labelBaseSp >= 18f ? 24 : 22) : 16);
        int vPad = dp(ctx, labelBaseSp >= 18f ? 12 : 11);
        btn.setPadding(hPad, vPad, hPad, vPad);
        btn.setMinimumHeight(dp(ctx, labelBaseSp >= 18f ? Math.max(50, rm.minTouchTargetDp) : rm.minTouchTargetDp));
        btn.setMinimumWidth(dp(ctx, rm.minTouchTargetDp));
        btn.setClickable(true);
        btn.setFocusable(true);
        btn.setContentDescription(label);
        btn.setOnClickListener(onClick);
        if (iconRes != 0) {
            ImageView iv = icon(ctx, iconRes, labelBaseSp >= 18f ? 21 : 20, fgColor);
            LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            ilp.rightMargin = dp(ctx, 8);
            btn.addView(iv);
        }
        TextView tv = singleLine(title(ctx, label, rm.sp(labelBaseSp), fgColor, primary));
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
        pill.setPadding(dp(ctx, 15), dp(ctx, 8), dp(ctx, 15), dp(ctx, 8));
        pill.setMinimumHeight(dp(ctx, 38));
        if (onClick != null) {
            pill.setClickable(true);
            pill.setFocusable(true);
            pill.setOnClickListener(onClick);
            pill.setContentDescription(label);
        }
        if (iconRes != 0) {
            ImageView iv = icon(ctx, iconRes, 18, iconTint);
            LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            ilp.rightMargin = dp(ctx, 8);
            pill.addView(iv);
        }
        pill.addView(singleLine(title(ctx, label, sp, fgColor, false)));
        return pill;
    }

    public static LinearLayout dotStatusPill(Context ctx, String label, int dotColor,
                                             int bgColor, int strokeColor, int fgColor,
                                             float sp, View.OnClickListener onClick) {
        LinearLayout pill = new LinearLayout(ctx);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(onClick != null
                ? rippleRoundRect(ctx, bgColor, strokeColor, 1f, 999f, 0x2A7DC8B4)
                : roundRect(ctx, bgColor, strokeColor, 1f, 999f));
        pill.setPadding(dp(ctx, 15), dp(ctx, 8), dp(ctx, 15), dp(ctx, 8));
        pill.setMinimumHeight(dp(ctx, 38));
        if (onClick != null) {
            pill.setClickable(true);
            pill.setFocusable(true);
            pill.setOnClickListener(onClick);
            pill.setContentDescription(label);
        }
        View dot = new View(ctx);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(dotColor);
        dot.setBackground(dg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(ctx, 7), dp(ctx, 7));
        dlp.rightMargin = dp(ctx, 8);
        pill.addView(dot, dlp);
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
