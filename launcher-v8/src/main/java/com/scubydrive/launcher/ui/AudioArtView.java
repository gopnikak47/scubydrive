package com.scubydrive.launcher.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Original dark Material 3 automotive audio artwork placeholder (zero copyrighted covers). */
public final class AudioArtView extends View {
    private final boolean dark;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF bounds = new RectF();
    private final float radiusPx;
    private Shader bgShader;
    private Shader glowShader;

    public AudioArtView(Context context, boolean dark, float radiusDp) {
        super(context);
        this.dark = dark;
        this.radiusPx = UiFactory.dp(context, radiusDp);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        bounds.set(0, 0, w, h);
        clipPath.reset();
        clipPath.addRoundRect(bounds, radiusPx, radiusPx, Path.Direction.CW);
        bgShader = new LinearGradient(0, 0, w, h,
                dark ? 0xFF14272B : 0xFFCFE4E0,
                dark ? 0xFF0E1618 : 0xFF9AC5BC,
                Shader.TileMode.CLAMP);
        glowShader = new RadialGradient(w * 0.5f, h * 0.48f, Math.max(w, h) * 0.48f,
                dark ? 0x557DC8B4 : 0x55FFFFFF,
                0x00000000, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int saved = canvas.save();
        canvas.clipPath(clipPath);

        paint.setStyle(Paint.Style.FILL);
        paint.setShader(bgShader);
        canvas.drawRect(bounds, paint);
        paint.setShader(glowShader);
        canvas.drawRect(bounds, paint);
        paint.setShader(null);

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float minSide = Math.min(w, h);

        // Acoustic concentric rings
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 1; i <= 4; i++) {
            float r = minSide * (0.14f + i * 0.085f);
            paint.setStrokeWidth(Math.max(2f, minSide * 0.008f));
            int alpha = dark ? (85 - i * 16) : (105 - i * 18);
            paint.setColor((alpha << 24) | (dark ? 0x7DC8B4 : 0x1D6D5C));
            canvas.drawCircle(cx, cy, r, paint);
        }

        // Center disc emblem
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(dark ? 0xFF1D3E36 : 0xFF1D6D5C);
        canvas.drawCircle(cx, cy, minSide * 0.14f, paint);

        // Equalizer bars inside emblem
        paint.setColor(dark ? 0xFF9EEAD5 : 0xFFFFFFFF);
        float barW = minSide * 0.024f;
        float barGap = minSide * 0.018f;
        float[] heights = {0.06f, 0.13f, 0.09f};
        float startX = cx - (3 * barW + 2 * barGap) * 0.5f;
        for (int i = 0; i < 3; i++) {
            float bh = minSide * heights[i];
            float bx = startX + i * (barW + barGap);
            canvas.drawRoundRect(new RectF(bx, cy - bh * 0.5f, bx + barW, cy + bh * 0.5f),
                    barW * 0.5f, barW * 0.5f, paint);
        }

        canvas.restoreToCount(saved);
    }
}
